
import json
import logging
import time
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Dict, Optional

from opcenter_mvp.config import load_config
from opcenter_mvp.llm import call_llm, LLMResult
from opcenter_mvp.mcp_client import MCPClient, ToolResult
from opcenter_mvp.queries import run_stats_query
from opcenter_mvp.query_pipeline_llm import run_query_pipeline

logger = logging.getLogger(__name__)


@dataclass
class ToolCallRecord:
    """Record of a tool call for the ledger."""
    step: int
    tool: str
    args: dict[str, Any]
    result: ToolResult
    timestamp: float = field(default_factory=time.time)


@dataclass
class AgentState:
    """State of the agent during a run."""
    messages: list[dict[str, Any]] = field(default_factory=list)
    tool_calls: list[ToolCallRecord] = field(default_factory=list)
    step_count: int = 0
    repeated_call_counts: Counter = field(default_factory=Counter)
    last_answer: str = ""
    validation_attempts: dict[str, int] = field(default_factory=dict)
    tool_call_count: int = 0  # Total tool calls made


def _default_max_tool_calls() -> int:
    """Default tool call cap (overridden by config per run)."""
    return 8


def _estimate_complexity(user_question: str, entities: Optional[Dict[str, Any]] = None) -> str:
    """
    Estimate question complexity to scale the tool call cap.

    Returns "simple", "moderate", or "complex".
    Heuristics:
    - Question length
    - Number of distinct entities mentioned
    - Multi-part indicators (and, then, also, which/where/how combos)
    """
    q = user_question or ""
    q_lower = q.lower()

    # Count entity mentions
    entity_count = 0
    if entities:
        for refs in entities.values():
            if refs:
                entity_count += len(refs)

    # Multi-part / dependency indicators
    multi_part = any(kw in q_lower for kw in [
        " and ", " then ", " also ", " plus ", " as well as ",
        "which", "where", "how many", "compare", "difference",
    ])

    length = len(q)

    if length > 200 or entity_count >= 4 or (multi_part and length > 120):
        return "complex"
    if length > 80 or entity_count >= 2 or multi_part:
        return "moderate"
    return "simple"


_COMPLEXITY_CAP_MULTIPLIER = {
    "simple": 1.0,   # base cap
    "moderate": 1.5, # 1.5x base
    "complex": 2.0,  # 2x base
}


def compute_max_tool_calls(
    user_question: str,
    base_cap: int = 8,
    entities: Optional[Dict[str, Any]] = None,
) -> int:
    """
    Compute the tool call cap for a question based on complexity.

    Simple questions keep the base cap; complex questions get a higher cap
    so they aren't cut off before gathering enough evidence.
    """
    complexity = _estimate_complexity(user_question, entities)
    multiplier = _COMPLEXITY_CAP_MULTIPLIER[complexity]
    cap = int(base_cap * multiplier)
    # Clamp to a sane range
    return max(4, min(cap, 30))


def load_system_prompt() -> str:
    """Load system prompt from file."""
    prompt_path = Path(__file__).parent.parent.parent / "prompts" / "system.md"
    if prompt_path.exists():
        return prompt_path.read_text(encoding="utf-8")
    return "You are an Opcenter assistant."


def build_tool_definitions(mcp_tools: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """Convert MCP tools to LLM function calling format."""
    tools = []
    for tool in mcp_tools:
        tools.append({
            "name": tool["name"],
            "description": tool.get("description", ""),
            "parameters": tool.get("parameters", {"type": "object", "properties": {}}),
        })
    # Add internal run_stats_query tool
    tools.append({
        "name": "run_stats_query",
        "description": "Run an approved statistics query from the catalog. Use for counts, statistics, and numerical questions.",
        "parameters": {
            "type": "object",
            "properties": {
                "question": {"type": "string", "description": "The statistical question to answer"}
            },
            "required": ["question"],
        },
    })
    # Add internal run_query_pipeline tool
    tools.append({
        "name": "run_query_pipeline",
        "description": "Build and validate a custom SQL query from natural language. Use when the user wants a specific query not in the stats catalog - e.g., 'show containers in rack', 'get container details for ID X', 'list all racks with containers', 'container history', 'join container with current status and location'. This runs a 7-step pipeline: understand question, find table, map relationships, check existing queries, build SQL, define parameters, test execution.",
        "parameters": {
            "type": "object",
            "properties": {
                "question": {"type": "string", "description": "The natural language question describing the query to build"}
            },
            "required": ["question"],
        },
    })
    return tools


def format_tool_result_for_model(result: ToolResult, tool_name: str) -> str:
    """Format tool result for model consumption."""
    return result.to_xml(tool_name)


def check_repeated_calls(state: AgentState, tool: str, args: dict[str, Any]) -> bool:
    """Check if same tool+args called 3 times in a row."""
    key = f"{tool}:{json.dumps(args, sort_keys=True)}"
    state.repeated_call_counts[key] += 1
    return state.repeated_call_counts[key] >= 3


def reset_repeated_calls(state: AgentState, tool: str, args: dict[str, Any]):
    """Reset repeated call counter for a different call."""
    key = f"{tool}:{json.dumps(args, sort_keys=True)}"
    # Reset all other keys
    for k in list(state.repeated_call_counts.keys()):
        if k != key:
            state.repeated_call_counts[k] = 0


def validate_clf_before_show(clf_code: str, state: AgentState, mcp_client: MCPClient) -> tuple[bool, str]:
    """
    Validate CLF code using validate_clf tool.
    Returns (is_valid, error_message).
    """
    max_retries = 3
    cache_key = clf_code.strip()[:100]  # First 100 chars as cache key

    for attempt in range(max_retries):
        result = mcp_client.call_tool("validate_clf", {"clf_code": clf_code})
        if result.ok:
            data = result.data
            if isinstance(data, str):
                try:
                    data = json.loads(data)
                except json.JSONDecodeError:
                    pass

            if isinstance(data, dict) and data.get("valid"):
                return True, ""
            else:
                errors = data.get("errors", []) if isinstance(data, dict) else []
                error_msg = "; ".join(e.get("message", str(e)) for e in errors)
                logger.warning("CLF validation failed (attempt %d/%d): %s", attempt + 1, max_retries, error_msg)
                if attempt < max_retries - 1:
                    # Ask model to fix
                    return False, error_msg
                return False, error_msg
        else:
            error_msg = result.error
            logger.warning("validate_clf tool error (attempt %d/%d): %s", attempt + 1, max_retries, error_msg)
            if attempt < max_retries - 1:
                continue
            return False, error_msg

    return False, "Max validation retries exceeded"


def run_agent(
    user_question: str,
    config: Optional[dict] = None,
    mcp_client: Optional[MCPClient] = None,
    max_steps: int = 10,
    on_thinking: Optional[Callable] = None,
    on_tool_start: Optional[Callable] = None,
    on_tool_complete: Optional[Callable] = None,
    on_final: Optional[Callable] = None,
) -> dict[str, Any]:
    """
    Run the agent tool loop.

    Args:
        user_question: The user's question
        config: Optional config override
        mcp_client: Optional pre-initialized MCP client
        max_steps: Maximum tool loop steps (default 10 - enough for query pipeline + answer)
        on_thinking: Callback(status) when LLM is thinking/deciding
        on_tool_start: Callback(tool_name, args) before tool executes
        on_tool_complete: Callback(tool_name, ok, result_summary) after tool completes
        on_final: Callback(answer) when final answer is ready

    Returns:
        Dict with answer, tool_calls ledger, and metadata
    """
    config = config or load_config()
    agent_cfg = config.get("agent", {})
    max_steps = max_steps or agent_cfg.get("max_steps", 10)
    max_repeated = agent_cfg.get("max_repeated_calls", 3)
    max_validation = agent_cfg.get("max_validation_retries", 3)

    # Tool call cap: base from config, scaled by question complexity
    base_cap = agent_cfg.get("max_tool_calls") or config.get("budget", {}).get("max_tool_calls_per_request", 8)
    max_tool_calls = compute_max_tool_calls(user_question, base_cap=base_cap)
    logger.info("Tool call cap set to %d (base=%d)", max_tool_calls, base_cap)

    # Model profile for the agent loop (all models configurable from config profiles)
    profile_cfg = config.get("profiles", {}).get("ticketing", {})
    agent_model = profile_cfg.get("model") or config.get("llm_gateway", {}).get("model", "")
    agent_max_tokens = profile_cfg.get("max_tokens")
    agent_temperature = profile_cfg.get("temperature")
    agent_reasoning = profile_cfg.get("reasoning")
    agent_timeout = profile_cfg.get("timeout")

    # Initialize MCP client
    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()
    elif not mcp_client._session:
        mcp_client.start()

    # Get available tools
    mcp_tools = mcp_client.list_tools()
    tool_definitions = build_tool_definitions(mcp_tools)

    # Load system prompt
    system_prompt = load_system_prompt()

    # Initialize state
    state = AgentState()
    state.messages = [
        {"role": "system", "content": system_prompt},
        {"role": "user", "content": user_question},
    ]

    logger.info("Starting agent run for: %s", user_question[:100])

    for step in range(max_steps):
        state.step_count = step + 1
        logger.debug("Step %d/%d", step + 1, max_steps)

        # Always pass tools - let LLM decide when to stop (by not calling tools)
        tools_to_pass = tool_definitions

        # Notify that LLM is thinking
        if on_thinking:
            on_thinking(f"Step {step + 1}/{max_steps}: LLM is thinking...")

        # Call LLM - pass tools only if we haven't gotten results yet
        try:
            result = call_llm(
                messages=state.messages,
                tools=tools_to_pass,
                model=agent_model,
                max_tokens=agent_max_tokens,
                temperature=agent_temperature,
                reasoning=agent_reasoning,
            )
        except Exception as e:
            logger.error("LLM call failed: %s", e)
            return {
                "answer": f"Error calling LLM: {e}",
                "tool_calls": [{"step": r.step, "tool": r.tool, "args": r.args, "ok": r.result.ok, "error": r.result.error} for r in state.tool_calls],
                "steps": state.step_count,
            }

        # Add assistant message to history
        state.messages.append(result.assistant_message)

        # Check for tool calls
        if not result.tool_calls:
            # No tool calls - final answer
            state.last_answer = result.content
            logger.info("Agent completed in %d steps", state.step_count)
            if on_final:
                on_final(state.last_answer)
            break

        # Notify that LLM decided to call tools
        if on_thinking:
            tool_names = [tc.get("function", {}).get("name", "?") for tc in result.tool_calls]
            on_thinking(f"LLM decided to call: {', '.join(tool_names)}")

        # Check tool call cap
        if state.tool_call_count >= max_tool_calls:
            # Force final answer without tools
            state.messages.append({
                "role": "user",
                "content": f"You have reached the maximum of {max_tool_calls} tool calls. Please provide your final answer now based on the information you have gathered."
            })
            try:
                final_result = call_llm(
                    messages=state.messages,
                    tools=[],  # No tools to force final answer
                    model=agent_model,
                    max_tokens=agent_max_tokens,
                    temperature=agent_temperature,
                    reasoning=agent_reasoning,
                )
                state.last_answer = final_result.content
            except Exception as e:
                logger.error("Final LLM call failed: %s", e)
                state.last_answer = "Stopped: reached maximum tool calls without a final answer."
            break

        # Execute each tool call
        stopped = False
        for tool_call in result.tool_calls:
            func = tool_call.get("function", {})
            tool_name = func.get("name", "")
            tool_args_str = func.get("arguments", "{}")

            try:
                tool_args = json.loads(tool_args_str) if isinstance(tool_args_str, str) else tool_args_str
            except json.JSONDecodeError:
                tool_args = {}

            logger.info("Tool call: %s(%s)", tool_name, json.dumps(tool_args)[:200])

            # Notify tool start
            if on_tool_start:
                on_tool_start(tool_name, tool_args)

            # Check repeated calls
            if check_repeated_calls(state, tool_name, tool_args):
                # Tell model to answer with what it has
                state.messages.append({
                    "role": "tool",
                    "tool_call_id": tool_call.get("id", f"call_{step}"),
                    "content": f"ERROR: Same tool call repeated {max_repeated} times. Please answer with what you have.",
                })
                # Stop the agent loop - answer with what we have
                state.last_answer = "Stopped: same tool call repeated too many times."
                stopped = True
                break

            reset_repeated_calls(state, tool_name, tool_args)

            # Handle internal run_stats_query tool
            if tool_name == "run_stats_query":
                question = tool_args.get("question", "")
                stats_result = run_stats_query(question, config, mcp_client)
                if stats_result.get("error"):
                    tool_result = ToolResult(ok=False, error=stats_result["error"])
                else:
                    tool_result = ToolResult(ok=True, data=stats_result)
            # Handle internal run_query_pipeline tool
            elif tool_name == "run_query_pipeline":
                question = tool_args.get("question", "")
                pipeline_result = run_query_pipeline(question, mcp_client, config)
                if pipeline_result.get("validation", {}).get("test_passed") is False:
                    tool_result = ToolResult(ok=False, error=pipeline_result.get("validation", {}).get("test_message", "Query pipeline failed"))
                else:
                    tool_result = ToolResult(ok=True, data=pipeline_result)
            else:
                # Call MCP tool
                tool_result = mcp_client.call_tool(tool_name, tool_args)

            # Increment tool call count
            state.tool_call_count += 1

            # Record in ledger
            record = ToolCallRecord(
                step=step + 1,
                tool=tool_name,
                args=tool_args,
                result=tool_result,
            )
            state.tool_calls.append(record)

            # Add tool result to messages
            state.messages.append({
                "role": "tool",
                "tool_call_id": tool_call.get("id", f"call_{step}"),
                "content": format_tool_result_for_model(tool_result, tool_name),
            })

        # After tool execution, mark that we've gotten tools so next iteration won't pass them
        has_gotten_tools = True

        if stopped:
            break

    # After loop, check if final answer contains NEWLY GENERATED CLF code that needs validation
    # Only validate if the model generated CLF code (not quoted from get_clf tool results)
    if state.last_answer and ("CLF " in state.last_answer or "clf " in state.last_answer.lower()):
        # Check if answer contains get_clf tool calls (quoted code) vs generated code
        # Quoted code from get_clf is shown verbatim; only validate generated code
        has_get_clf_calls = any(tc.tool == "get_clf" for tc in state.tool_calls)
        if not has_get_clf_calls:
            # Model generated CLF code - validate it
            logger.debug("Checking for generated CLF code in final answer")
            # Note: Full validation of generated code should happen during generation
        else:
            logger.debug("Answer contains quoted CLF code from get_clf - no validation needed")

    # Fallback: if no answer yet but we have tool results, generate one
    if not state.last_answer and state.tool_calls:
        # Build a summary from tool results
        tool_summaries = []
        for tc in state.tool_calls:
            if tc.result.ok and tc.result.data:
                data_str = str(tc.result.data)[:500]
                tool_summaries.append(f"- {tc.tool}: {data_str}")
            elif not tc.result.ok:
                tool_summaries.append(f"- {tc.tool}: ERROR - {tc.result.error}")

        if tool_summaries:
            state.last_answer = "Based on the tool results:\n" + "\n".join(tool_summaries)
            logger.info("Generated fallback answer from %d tool results", len(tool_summaries))

    return {
        "answer": state.last_answer or (result.content if 'result' in locals() else "No answer generated"),
        "tool_calls": [
            {
                "step": r.step,
                "tool": r.tool,
                "args": r.args,
                "ok": r.result.ok,
                "data": r.result.data if r.result.ok else None,
                "error": r.result.error if not r.result.ok else None,
                "truncated": r.result.truncated,
            }
            for r in state.tool_calls
        ],
        "steps": state.step_count,
        "usage": result.usage if 'result' in locals() else {},
    }


def run_agent_streaming(
    user_question: str,
    config: Optional[dict] = None,
    mcp_client: Optional[MCPClient] = None,
    max_steps: int = 15,
    on_thinking: Optional[Callable] = None,
    on_tool_start: Optional[Callable] = None,
    on_tool_complete: Optional[Callable] = None,
    on_tool_call: Optional[Callable] = None,
    on_final: Optional[Callable] = None,
) -> dict[str, Any]:
    """
    Run agent with streaming callbacks for CLI.

    Args:
        on_thinking: Callback(status) when LLM is thinking/deciding
        on_tool_start: Callback(tool_name, args) before tool executes
        on_tool_complete: Callback(tool_name, ok, result_summary) after tool completes
        on_tool_call: Callback(tool_name, args, result) when tool completes (legacy)
        on_final: Callback(answer) when done
    """
    config = config or load_config()
    agent_cfg = config.get("agent", {})
    max_repeated = agent_cfg.get("max_repeated_calls", 3)

    # Tool call cap: base from config, scaled by question complexity
    base_cap = agent_cfg.get("max_tool_calls") or config.get("budget", {}).get("max_tool_calls_per_request", 8)
    max_tool_calls = compute_max_tool_calls(user_question, base_cap=base_cap)
    logger.info("Streaming tool call cap set to %d (base=%d)", max_tool_calls, base_cap)

    # Model profile for the agent loop (all models configurable from config profiles)
    profile_cfg = config.get("profiles", {}).get("ticketing", {})
    agent_model = profile_cfg.get("model") or config.get("llm_gateway", {}).get("model", "")
    agent_max_tokens = profile_cfg.get("max_tokens")
    agent_temperature = profile_cfg.get("temperature")
    agent_reasoning = profile_cfg.get("reasoning")

    if mcp_client is None:
        mcp_client = MCPClient(config)
        mcp_client.start()

    mcp_tools = mcp_client.list_tools()
    tool_definitions = build_tool_definitions(mcp_tools)
    system_prompt = load_system_prompt()

    state = AgentState()
    state.messages = [
        {"role": "system", "content": system_prompt},
        {"role": "user", "content": user_question},
    ]

    for step in range(max_steps):
        state.step_count = step + 1

        # Always pass tools - let the LLM decide when to stop by not calling tools
        tools_to_pass = tool_definitions

        # Notify that LLM is thinking
        if on_thinking:
            on_thinking(f"Step {step + 1}/{max_steps}: LLM is thinking...")

        # Call LLM - pass tools only if we haven't gotten results yet
        result = call_llm(
            messages=state.messages,
            tools=tools_to_pass,
            model=agent_model,
            max_tokens=agent_max_tokens,
            temperature=agent_temperature,
            reasoning=agent_reasoning,
        )

        state.messages.append(result.assistant_message)

        if not result.tool_calls:
            state.last_answer = result.content
            if on_final:
                on_final(result.content)
            break

        # Notify that LLM decided to call tools
        if on_thinking:
            tool_names = [tc.get("function", {}).get("name", "?") for tc in result.tool_calls]
            on_thinking(f"LLM decided to call: {', '.join(tool_names)}")

        # Check tool call cap
        if state.tool_call_count >= max_tool_calls:
            state.messages.append({
                "role": "user",
                "content": f"You have reached the maximum of {max_tool_calls} tool calls. Please provide your final answer now based on the information you have gathered."
            })
            try:
                final_result = call_llm(
                    messages=state.messages,
                    tools=[],  # No tools to force final answer
                    model=agent_model,
                    max_tokens=agent_max_tokens,
                    temperature=agent_temperature,
                    reasoning=agent_reasoning,
                )
                state.last_answer = final_result.content
                if on_final:
                    on_final(state.last_answer)
            except Exception as e:
                logger.error("Final LLM call failed: %s", e)
                state.last_answer = "Stopped: reached maximum tool calls without a final answer."
                if on_final:
                    on_final(state.last_answer)
            break

        stopped = False
        for tool_call in result.tool_calls:
            func = tool_call.get("function", {})
            tool_name = func.get("name", "")
            tool_args_str = func.get("arguments", "{}")

            try:
                tool_args = json.loads(tool_args_str) if isinstance(tool_args_str, str) else tool_args_str
            except json.JSONDecodeError:
                tool_args = {}

            if check_repeated_calls(state, tool_name, tool_args):
                state.messages.append({
                    "role": "tool",
                    "tool_call_id": tool_call.get("id", f"call_{step}"),
                    "content": f"ERROR: Same tool call repeated {max_repeated} times. Please answer with what you have.",
                })
                # Stop the agent loop - answer with what we have
                state.last_answer = "Stopped: same tool call repeated too many times."
                stopped = True
                break

            reset_repeated_calls(state, tool_name, tool_args)

            # Notify tool start
            if on_tool_start:
                on_tool_start(tool_name, tool_args)

            if tool_name == "run_stats_query":
                question = tool_args.get("question", "")
                stats_result = run_stats_query(question, config, mcp_client)
                if stats_result.get("error"):
                    tool_result = ToolResult(ok=False, error=stats_result["error"])
                else:
                    tool_result = ToolResult(ok=True, data=stats_result)
            elif tool_name == "run_query_pipeline":
                question = tool_args.get("question", "")
                pipeline_result = run_query_pipeline(question, mcp_client, config)
                if pipeline_result.get("validation", {}).get("test_passed") is False:
                    tool_result = ToolResult(ok=False, error=pipeline_result.get("validation", {}).get("test_message", "Query pipeline failed"))
                else:
                    tool_result = ToolResult(ok=True, data=pipeline_result)
            else:
                tool_result = mcp_client.call_tool(tool_name, tool_args)

            # Increment tool call count
            state.tool_call_count += 1

            record = ToolCallRecord(step=step + 1, tool=tool_name, args=tool_args, result=tool_result)
            state.tool_calls.append(record)

            # Notify tool complete
            if on_tool_complete:
                ok = tool_result.ok
                summary = str(tool_result.data)[:100] if tool_result.ok else str(tool_result.error)
                on_tool_complete(tool_name, ok, summary)

            if on_tool_call:
                on_tool_call(tool_name, tool_args, tool_result)

            state.messages.append({
                "role": "tool",
                "tool_call_id": tool_call.get("id", f"call_{step}"),
                "content": format_tool_result_for_model(tool_result, tool_name),
            })

        if stopped:
            break

    return {
        "answer": state.last_answer,
        "tool_calls": [
            {
                "step": r.step,
                "tool": r.tool,
                "args": r.args,
                "ok": r.result.ok,
                "data": r.result.data if r.result.ok else None,
                "error": r.result.error if not r.result.ok else None,
                "truncated": r.result.truncated,
            }
            for r in state.tool_calls
        ],
        "steps": state.step_count,
    }


if __name__ == "__main__":
    # Quick test
    import sys
    sys.path.insert(0, str(Path(__file__).parent.parent.parent / "tests"))
    from fake_mcp_server import create_server
    # Would need async test setup
    print("Agent module loaded. Use run_agent() or run_agent_streaming().")