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
    agent_mode: str = Field("orchestrator", description="orchestrator (default) | legacy_single | legacy_multi")
    history: List[Dict[str, str]] = Field(default_factory=list, description="Previous turns: [{user, assistant}]")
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
        result = await asyncio.to_thread(
            run_agent_loop,
            request.question,
            config=config,
            mcp_client=client,
            agent_mode=request.agent_mode,
            max_steps=request.max_steps,
            history=request.history,
        )
        md = result.get("metadata", {})
        return ChatResponse(
            answer=result.get("answer", ""),
            stages=md.get("stages", []),
            intent=str(md.get("intent", "")),
            confidence=float(md.get("confidence") or 0.0),
            validation_errors=md.get("validation_errors", []),
            tool_calls=result.get("tool_calls", []),
            step_history=result.get("step_history", []),
            metadata=md,
        )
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
    history: Optional[List[Dict[str, str]]] = None,
) -> AsyncGenerator[str, None]:
    """Run the agent in a worker thread and stream SSE events as they happen."""
    client = _get_mcp_client()
    config = _config or load_config()
    loop = asyncio.get_running_loop()
    queue: asyncio.Queue = asyncio.Queue()

    def emit(event: Dict[str, Any]):
        loop.call_soon_threadsafe(queue.put_nowait, event)

    def on_stage(stage: str, event: Dict[str, Any], detail: Dict[str, Any]):
        emit({"type": "stage", "stage": stage, "timestamp": detail.get("timestamp", time.time()),
              "snapshot": detail.get("state_snapshot", {})})

    def on_tool_start(tool: str, args: Dict[str, Any]):
        emit({"type": "tool_start", "tool": tool, "args": args})

    def on_tool_complete(tool: str, ok: bool, summary: str):
        emit({"type": "tool_complete", "tool": tool, "ok": ok, "summary": summary})

    def on_thinking(status: str):
        emit({"type": "thinking", "status": status})

    def work():
        try:
            result = run_agent_loop(
                question, config=config, mcp_client=client, agent_mode=agent_mode, max_steps=max_steps,
                history=history, on_stage=on_stage, on_tool_start=on_tool_start,
                on_tool_complete=on_tool_complete, on_thinking=on_thinking,
            )
            md = result.get("metadata", {})
            emit({"type": "final", "answer": result.get("answer", ""), "stages": md.get("stages", []),
                  "intent": md.get("intent", ""), "confidence": md.get("confidence", 0.0),
                  "validation_errors": md.get("validation_errors", []),
                  "tool_calls": result.get("tool_calls", []),
                  "step_history": result.get("step_history", []), "metadata": md})
        except Exception as e:
            logger.exception("Streaming agent failed")
            emit({"type": "error", "error": str(e)})
        finally:
            emit({"type": "done"})

    task = loop.run_in_executor(None, work)
    while True:
        event = await queue.get()
        yield f"data: {json.dumps(event, default=str)}\n\n"
        if event["type"] == "done":
            break
    await task


@app.post("/chat/stream")
async def chat_streaming(request: ChatRequest):
    """Streaming chat endpoint using Server-Sent Events."""
    return StreamingResponse(
        _stream_agent(
            question=request.question,
            agent_mode=request.agent_mode,
            max_steps=request.max_steps,
            history=request.history,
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
