"""
FastAPI backend for Opcenter Agent.
Provides streaming and non-streaming chat endpoints.
"""
import asyncio
import json
import logging
import sys
import time
import uuid
from pathlib import Path
from typing import Any, AsyncGenerator, Dict, List, Optional

# Add src to path
sys.path.insert(0, str(Path(__file__).parent.parent / "src"))

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient
from opcenter_mvp.agents.loop import run_agent_loop

logger = logging.getLogger(__name__)

# ---------------------------------------------------------------------------
# FastAPI app
# ---------------------------------------------------------------------------
app = FastAPI(
    title="Opcenter Agent API",
    description="Streaming and non-streaming chat endpoints for the Opcenter troubleshooting agent",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ---------------------------------------------------------------------------
# Global MCP client (lazy init)
# ---------------------------------------------------------------------------
_mcp_client: Optional[MCPClient] = None
_config: Optional[Dict[str, Any]] = None


def _get_mcp_client() -> MCPClient:
    global _mcp_client, _config
    if _mcp_client is None:
        _config = load_config()
        _mcp_client = MCPClient(_config)
        _mcp_client.start()
    return _mcp_client


# ---------------------------------------------------------------------------
# Request / Response models
# ---------------------------------------------------------------------------
class ChatRequest(BaseModel):
    question: str = Field(..., description="The user's question")
    agent_mode: str = Field("single", description="Agent mode: single or multi (single is default, works better)")
    max_steps: int = Field(25, description="Maximum tool steps")


class StageEvent(BaseModel):
    stage: str
    timestamp: float
    state_snapshot: Dict[str, Any]


class ToolCallEvent(BaseModel):
    step: int
    tool: str
    args: Dict[str, Any]
    ok: bool
    error: Optional[str] = None
    data: Optional[Any] = None


class ChatResponse(BaseModel):
    answer: str
    stages: List[str]
    intent: str
    confidence: float
    validation_errors: List[str]
    tool_calls: List[Dict[str, Any]]
    step_history: List[Dict[str, Any]]
    metadata: Dict[str, Any]


# ---------------------------------------------------------------------------
# Health endpoint
# ---------------------------------------------------------------------------
@app.get("/health")
async def health():
    return {"status": "ok", "service": "opcenter-agent"}


# ---------------------------------------------------------------------------
# Tools endpoint
# ---------------------------------------------------------------------------
@app.get("/tools")
async def list_tools():
    client = _get_mcp_client()
    tools = client.list_tools()
    return {"tools": tools}


# ---------------------------------------------------------------------------
# Non-streaming chat endpoint
# ---------------------------------------------------------------------------
@app.post("/chat", response_model=ChatResponse)
async def chat_non_streaming(request: ChatRequest):
    client = _get_mcp_client()
    config = _config or load_config()

    try:
        result = run_agent_loop(
            request.question,
            config=config,
            mcp_client=client,
            agent_mode=request.agent_mode,
            max_steps=request.max_steps,
        )
        return ChatResponse(**result)
    except Exception as e:
        logger.exception("Chat endpoint failed")
        raise HTTPException(status_code=500, detail=str(e))


# ---------------------------------------------------------------------------
# Streaming chat endpoint (SSE)
# ---------------------------------------------------------------------------
async def _stream_agent(
    question: str,
    agent_mode: str,
    max_steps: int,
) -> AsyncGenerator[str, None]:
    """Run the agent and yield SSE events for each stage/tool call."""
    client = _get_mcp_client()
    config = _config or load_config()

    # Collect events for the final response
    stages: List[str] = []
    stage_details: List[Dict[str, Any]] = []
    tool_calls: List[Dict[str, Any]] = []

    def on_stage(stage: str, event: Dict[str, Any], step_detail: Dict[str, Any]):
        stages.append(stage)
        stage_details.append(step_detail)
        # Yield stage event
        data = json.dumps({
            "type": "stage",
            "stage": stage,
            "timestamp": step_detail.get("timestamp", time.time()),
            "snapshot": step_detail.get("state_snapshot", {}),
        })
        yield f"data: {data}\n\n"

    def on_tool_call(tool_name: str, args: Dict[str, Any], result: Any):
        ok = result.ok if hasattr(result, 'ok') else True
        error = result.error if hasattr(result, 'error') and not ok else None
        data_result = result.data if hasattr(result, 'data') and ok else None
        tool_calls.append({
            "tool": tool_name,
            "args": args,
            "ok": ok,
            "error": error,
            "data": data_result,
        })
        data = json.dumps({
            "type": "tool_call",
            "tool": tool_name,
            "args": args,
            "ok": ok,
            "error": error,
        })
        yield f"data: {data}\n\n"

    def on_final(answer: str):
        # Stored for the final message
        pass

    # We need to capture the final answer separately since run_agent_loop
    # calls on_final synchronously. We'll use a mutable container.
    final_container: Dict[str, Any] = {}

    def on_final_capture(answer: str):
        final_container["answer"] = answer

    try:
        result = run_agent_loop(
            question,
            config=config,
            mcp_client=client,
            agent_mode=agent_mode,
            max_steps=max_steps,
            on_stage=on_stage,
            on_tool_call=on_tool_call,
            on_final=on_final_capture,
        )

        # Yield final answer
        final_data = json.dumps({
            "type": "final",
            "answer": result.get("answer", ""),
            "stages": result.get("metadata", {}).get("stages", []),
            "intent": result.get("metadata", {}).get("intent", ""),
            "confidence": result.get("metadata", {}).get("confidence", 0.0),
            "validation_errors": result.get("metadata", {}).get("validation_errors", []),
            "tool_calls": tool_calls,
            "step_history": stage_details,
            "metadata": result.get("metadata", {}),
        })
        yield f"data: {final_data}\n\n"
        yield f"data: {json.dumps({'type': 'done'})}\n\n"

    except Exception as e:
        logger.exception("Streaming agent failed")
        error_data = json.dumps({
            "type": "error",
            "error": str(e),
        })
        yield f"data: {error_data}\n\n"


@app.post("/chat/stream")
async def chat_streaming(request: ChatRequest):
    """Streaming chat endpoint using Server-Sent Events."""
    return StreamingResponse(
        _stream_agent(
            question=request.question,
            agent_mode=request.agent_mode,
            max_steps=request.max_steps,
        ),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "Connection": "keep-alive",
            "X-Accel-Buffering": "no",
        },
    )


# ---------------------------------------------------------------------------
# Startup / Shutdown
# ---------------------------------------------------------------------------
@app.on_event("startup")
async def startup():
    _get_mcp_client()
    logger.info("Opcenter Agent API started")


@app.on_event("shutdown")
async def shutdown():
    global _mcp_client
    if _mcp_client:
        _mcp_client.stop()
        _mcp_client = None
    logger.info("Opcenter Agent API stopped")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
