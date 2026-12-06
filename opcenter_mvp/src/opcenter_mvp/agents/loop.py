"""
Entry point used by the CLI and the API.

All questions go through the Orchestrator (plan -> parallel tools -> checks ->
answer). The old LangGraph multi-agent pipeline and the legacy single-agent
loop are kept for comparison only:
  agent_mode="legacy_single" -> opcenter_mvp.agent.run_agent_streaming
  agent_mode="legacy_multi"  -> opcenter_mvp.legacy.graph_loop (needs langgraph, psycopg)
"single" / "multi" are accepted for backward compatibility and both use the orchestrator.
"""
from __future__ import annotations

import logging
from typing import Any, Callable, Dict, List, Literal, Optional

from opcenter_mvp.config import load_config
from opcenter_mvp.mcp_client import MCPClient

logger = logging.getLogger(__name__)

AgentMode = Literal["orchestrator", "single", "multi", "legacy_single", "legacy_multi"]

_orchestrators: Dict[int, Any] = {}


def _get_orchestrator(config: Dict[str, Any], mcp_client: MCPClient):
    from opcenter_mvp.orchestrator import Orchestrator
    key = id(mcp_client)
    orch = _orchestrators.get(key)
    if orch is None or orch.config is not config:
        orch = Orchestrator(config, mcp_client)
        _orchestrators.clear()
        _orchestrators[key] = orch
    return orch


def run_agent_loop(
    user_question: str,
    config: Dict[str, Any] = None,
    mcp_client: Optional[MCPClient] = None,
    max_steps: int = 25,
    on_thinking: Optional[Callable] = None,
    on_tool_start: Optional[Callable] = None,
    on_tool_complete: Optional[Callable] = None,
    on_tool_call: Optional[Callable] = None,
    on_final: Optional[Callable] = None,
    on_stage: Optional[Callable] = None,
    on_step_detail: Optional[Callable] = None,
    agent_mode: AgentMode = "orchestrator",
    history: Optional[List[Dict[str, str]]] = None,
) -> Dict[str, Any]:
    config = config or load_config()

    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()
    elif not getattr(mcp_client, "_session", None):
        mcp_client.start()

    if agent_mode == "legacy_multi":
        from opcenter_mvp.legacy.graph_loop import run_agent_loop as legacy
        return legacy(user_question, config=config, mcp_client=mcp_client, max_steps=max_steps,
                      on_thinking=on_thinking, on_tool_start=on_tool_start,
                      on_tool_complete=on_tool_complete, on_tool_call=on_tool_call, on_final=on_final,
                      on_stage=on_stage, on_step_detail=on_step_detail, agent_mode="multi")
    if agent_mode == "legacy_single":
        from opcenter_mvp.agent import run_agent_streaming
        return run_agent_streaming(user_question, config=config, mcp_client=mcp_client, max_steps=max_steps,
                                   on_thinking=on_thinking, on_tool_start=on_tool_start,
                                   on_tool_complete=on_tool_complete, on_tool_call=on_tool_call,
                                   on_final=on_final)

    def _on_stage(stage, event, detail):
        if on_stage:
            on_stage(stage, event, detail)
        if on_step_detail:
            on_step_detail(detail)

    try:
        return _get_orchestrator(config, mcp_client).answer(
            user_question,
            history=history,
            on_thinking=on_thinking,
            on_tool_start=on_tool_start,
            on_tool_complete=on_tool_complete,
            on_tool_call=on_tool_call,
            on_final=on_final,
            on_stage=_on_stage,
        )
    except Exception as e:
        logger.exception("Orchestrator failed")
        return {
            "answer": f"Agent error: {e}",
            "tool_calls": [],
            "steps": 0,
            "step_history": [],
            "usage": {"model_calls": 0},
            "metadata": {"confidence": 0.0, "validation_errors": [str(e)], "stages": [],
                         "intent": "error", "mode": "error"},
        }


def run_agent_streaming(*args, **kwargs):
    """Backward-compatible export (legacy single-agent loop)."""
    from opcenter_mvp.agent import run_agent_streaming as _r
    return _r(*args, **kwargs)


__all__ = ["run_agent_loop", "run_agent_streaming", "AgentMode"]
