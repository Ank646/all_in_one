#!/usr/bin/env python3

import sys
import json
import time
from pathlib import Path
from typing import Optional, Callable, Dict, Any, Literal

# Add src to path for imports
sys.path.insert(0, str(Path(__file__).parent.parent))

from opcenter_mvp.config import load_config
from opcenter_mvp.agents.loop import run_agent_loop, AgentMode
from opcenter_mvp.mcp_client import MCPClient

AgentModeType = Literal["single", "multi"]


class CLI:
    """Terminal chat interface for Opcenter Assistant."""

    def __init__(self, config: dict = None, agent_mode: AgentModeType = "single"):
        self.config = load_config()
        self.agent_mode = agent_mode
        self.mcp_client = MCPClient(self.config)
        self.history = []  # Conversation history
        self.last_ledger = []  # Tool call ledger from last answer
        self.last_step_history = []  # Detailed step history from last answer

    def start(self):
        """Start the MCP client."""
        print("Starting MCP connection...")
        try:
            self.mcp_client.start()
            tools = self.mcp_client.list_tools()
            print(f"Connected! {len(tools)} tools available.")
        except Exception as e:
            print(f"Warning: MCP connection failed: {e}")
            print("Running in offline mode (no codebase access).")

    def stop(self):
        """Stop the MCP client."""
        self.mcp_client.stop()

    def print_thinking(self, status: str):
        """Print LLM thinking/status updates in real time."""
        print(f"  [THINKING] {status}")

    def print_tool_start(self, tool_name: str, args: dict):
        """Print tool start notification before execution."""
        args_str = json.dumps(args, ensure_ascii=False)
        if len(args_str) > 100:
            args_str = args_str[:100] + "..."
        print(f"  [TOOL START] {tool_name}({args_str})")

    def print_tool_complete(self, tool_name: str, ok: bool, summary: str):
        """Print tool completion notification after execution."""
        status = "OK" if ok else "FAIL"
        print(f"  [TOOL COMPLETE] {tool_name} -> {status} {summary[:80]}")

    def print_tool_call(self, tool_name: str, args: dict, result):
        """Print tool call as it runs (legacy callback)."""
        args_str = json.dumps(args, ensure_ascii=False)
        if len(args_str) > 100:
            args_str = args_str[:100] + "..."
        status = "OK" if result.ok else "FAIL"
        print(f"  [TOOL] {tool_name}({args_str}) -> {status}")
        if not result.ok:
            print(f"    Error: {result.error}")

    def print_final(self, answer: str):
        """Print final answer."""
        # Handle Unicode safely on Windows
        try:
            print(f"\n{'='*60}")
            print("FINAL ANSWER")
            print(f"{'='*60}")
            print(answer)
            print(f"{'='*60}\n")
        except UnicodeEncodeError:
            # Fallback: encode to ASCII-safe
            safe_answer = answer.encode('ascii', errors='replace').decode('ascii')
            print(f"\n{'='*60}")
            print("FINAL ANSWER")
            print(f"{'='*60}")
            print(safe_answer)
            print(f"{'='*60}\n")

    def print_stage_start(self, stage: str, event: Dict[str, Any], step_detail: Dict[str, Any] = None):
        """Print when a pipeline stage starts."""
        snapshot = step_detail.get("state_snapshot", {}) if step_detail else {}

        stage_icons = {
            "router": "🧭",
            "investigation": "🔍",
            "statistics": "📊",
            "rag": "📚",
            "planner": "📋",
            "synthesis": "✍️",
            "validation": "✅",
        }
        icon = stage_icons.get(stage, "⚙️")

        print(f"\n{icon} Stage: {stage.upper()}")

        # Show intent if available
        intent = snapshot.get("intent", "")
        if intent:
            print(f"   Intent: {intent}")

        # Show entities if available
        entities = snapshot.get("entities", {})
        if entities:
            entity_str = ", ".join([f"{k}: {', '.join(v)}" for k, v in entities.items() if v])
            if entity_str:
                print(f"   Entities: {entity_str}")

        # Show sub-questions if available
        sub_questions = snapshot.get("sub_questions", [])
        if sub_questions:
            print(f"   Sub-questions ({len(sub_questions)}):")
            for i, sq in enumerate(sub_questions, 1):
                print(f"     {i}. {sq}")

        # Show specialist assignments if available
        assignments = snapshot.get("specialist_assignments", {})
        if assignments:
            print(f"   Specialist Assignments:")
            for spec, questions in assignments.items():
                if questions:
                    print(f"     {spec}: {len(questions)} question(s)")

        # Show needs_breakdown if true
        needs_breakdown = snapshot.get("needs_breakdown", False)
        if needs_breakdown:
            print(f"   Breakdown: Required (complex dependent question)")

    def print_step_detail(self, step_detail: Dict[str, Any]):
        """Print detailed step information during execution."""
        stage = step_detail.get("stage", "unknown")
        snapshot = step_detail.get("state_snapshot", {})

        # Build a readable step summary
        lines = [f"\n{'─'*60}"]
        lines.append(f"STAGE: {stage.upper()}")
        lines.append(f"{'─'*60}")

        # Intent
        intent = snapshot.get("intent", "")
        if intent:
            lines.append(f"  Intent: {intent}")

        # Entities
        entities = snapshot.get("entities", {})
        if entities:
            entity_str = ", ".join([f"{k}: {', '.join(v)}" for k, v in entities.items() if v])
            if entity_str:
                lines.append(f"  Entities: {entity_str}")

        # Sub-questions
        sub_questions = snapshot.get("sub_questions", [])
        if sub_questions:
            lines.append(f"  Sub-questions ({len(sub_questions)}):")
            for i, sq in enumerate(sub_questions, 1):
                lines.append(f"    {i}. {sq}")

        # Specialist assignments
        assignments = snapshot.get("specialist_assignments", {})
        if assignments:
            lines.append(f"  Specialist Assignments:")
            for spec, questions in assignments.items():
                if questions:
                    lines.append(f"    {spec}: {len(questions)} question(s)")

        # Needs breakdown
        needs_breakdown = snapshot.get("needs_breakdown", False)
        if needs_breakdown:
            lines.append(f"  Breakdown: Required (complex dependent question)")

        # Findings count
        findings_count = snapshot.get("findings_count", 0)
        if findings_count > 0:
            lines.append(f"  Findings: {findings_count}")

        # Tool call count
        tool_call_count = snapshot.get("tool_call_count", 0)
        if tool_call_count > 0:
            lines.append(f"  Tool Calls: {tool_call_count}")

        # Confidence
        confidence = snapshot.get("confidence", 0.0)
        try:
            if float(confidence) > 0:
                lines.append(f"  Confidence: {float(confidence):.2f}")
            elif isinstance(confidence, str) and confidence:
                lines.append(f"  Confidence: {confidence}")
        except (TypeError, ValueError):
            if isinstance(confidence, str) and confidence:
                lines.append(f"  Confidence: {confidence}")

        # Validation errors
        val_errors = snapshot.get("validation_errors", [])
        if val_errors:
            lines.append(f"  Validation Errors: {len(val_errors)}")
            for e in val_errors:
                lines.append(f"    - {e}")

        # Answer length (synthesis stage)
        answer_len = snapshot.get("answer_length", 0)
        if answer_len > 0:
            lines.append(f"  Answer Length: {answer_len} chars")

        lines.append(f"{'─'*60}\n")
        print("\n".join(lines))

    def cmd_tools(self):
        """List available tools."""
        tools = self.mcp_client.list_tools()
        print(f"\nAvailable tools ({len(tools)}):")
        for tool in sorted(tools, key=lambda t: t["name"]):
            desc = tool.get("description", "").split(".")[0]
            print(f"  {tool['name']}: {desc}")

    def cmd_reset(self):
        """Reset conversation history."""
        self.history = []
        self.last_ledger = []
        self.last_step_history = []
        print("Conversation history cleared.")

    def cmd_trace(self):
        """Show tool call ledger from last answer."""
        if not self.last_ledger:
            print("No tool calls in last answer.")
            return
        print(f"\nTool call ledger ({len(self.last_ledger)} calls):")
        for i, call in enumerate(self.last_ledger, 1):
            status = "OK" if call["ok"] else "FAIL"
            args_str = json.dumps(call["args"], ensure_ascii=False)
            if len(args_str) > 80:
                args_str = args_str[:80] + "..."
            print(f"  {i}. [{status}] Step {call['step']}: {call['tool']}({args_str})")
            if not call["ok"] and call.get("error"):
                print(f"     Error: {call['error']}")

    def cmd_steps(self):
        """Show detailed step history from last answer."""
        if not self.last_step_history:
            print("No step history in last answer.")
            return
        print(f"\nStep-by-step execution history ({len(self.last_step_history)} stages):")
        for i, step in enumerate(self.last_step_history, 1):
            snapshot = step.get("state_snapshot", {})
            stage = step.get("stage", "unknown")
            print(f"\n  {i}. [{stage.upper()}]")
            intent = snapshot.get("intent", "")
            if intent:
                print(f"     Intent: {intent}")
            findings = snapshot.get("findings_count", 0)
            if findings > 0:
                print(f"     Findings: {findings}")
            tc = snapshot.get("tool_call_count", 0)
            if tc > 0:
                print(f"     Tool Calls: {tc}")
            conf = snapshot.get("confidence", 0.0)
            try:
                if float(conf) > 0:
                    print(f"     Confidence: {float(conf):.2f}")
            except (TypeError, ValueError):
                if isinstance(conf, str) and conf:
                    print(f"     Confidence: {conf}")

    def set_agent_mode(self, mode: AgentModeType):
        """Set the agent mode."""
        self.agent_mode = mode
        mode_name = "Multi-Agent (LangGraph)" if mode == "multi" else "Single-Agent (Legacy)"
        print(f"Agent mode set to: {mode_name}")


    def run(self):
        """Main chat loop."""
        self.start()

        print("\n" + "=" * 60)
        print("Opcenter Assistant MVP")
        print("=" * 60)
        print("Commands:")
        print("  /tools      - List available tools")
        print("  /reset      - Clear conversation history")
        print("  /trace      - Show tool call ledger from last answer")
        print("  /steps      - Show detailed step history from last answer")
        # print("  /mode single - Switch to single-agent mode")
        # print("  /mode multi  - Switch to multi-agent mode")
        # print("  /mode        - Show current agent mode")
        print("  /exit       - Quit")
        # print(f"  Current mode: {'Multi-Agent (LangGraph)' if self.agent_mode == 'multi' else 'Single-Agent (Legacy)'}")
        print("=" * 60 + "\n")

        try:
            while True:
                try:
                    user_input = input("> ").strip()
                except (EOFError, KeyboardInterrupt):
                    print("\nExiting...")
                    break

                if not user_input:
                    continue

                # Handle commands
                if user_input == "/exit":
                    break
                elif user_input == "/tools":
                    self.cmd_tools()
                    continue
                elif user_input == "/reset":
                    self.cmd_reset()
                    continue
                elif user_input == "/trace":
                    self.cmd_trace()
                    continue
                elif user_input == "/steps":
                    self.cmd_steps()
                    continue
                elif user_input == "/mode":
                    print(f"Current mode: {'Multi-Agent (LangGraph)' if self.agent_mode == 'multi' else 'Single-Agent (Legacy)'}")
                    continue
                elif user_input.startswith("/mode "):
                    parts = user_input.split()
                    if len(parts) == 2:
                        if parts[1] == "single":
                            self.set_agent_mode("single")
                        elif parts[1] == "multi":
                            self.set_agent_mode("multi")
                        else:
                            print("Invalid mode. Use 'single' or 'multi'.")
                    continue

                # Run agent with real-time progress
                try:
                    print("\n🔍 Processing your question...\n")
                except UnicodeEncodeError:
                    print("\nProcessing your question...\n")
                start_time = time.time()

                result = run_agent_loop(
                    user_input,
                    config=self.config,
                    mcp_client=self.mcp_client,
                    max_steps=self.config.get("agent", {}).get("max_steps", 15),
                    on_thinking=self.print_thinking,
                    on_tool_start=self.print_tool_start,
                    on_tool_complete=self.print_tool_complete,
                    on_tool_call=self.print_tool_call,
                    on_final=self.print_final,
                    on_stage=self.print_stage_start,
                    on_step_detail=self.print_step_detail,
                    agent_mode=self.agent_mode,
                )

                elapsed = time.time() - start_time

                # Store ledger for /trace
                self.last_ledger = result.get("tool_calls", [])

                # Store step history for /steps
                self.last_step_history = result.get("step_history", [])

                # Print execution summary
                metadata = result.get("metadata", {})
                print(f"\n{'─'*60}")
                print("✅ Execution Complete")
                print(f"{'─'*60}")
                print(f"  Mode: {metadata.get('mode', 'unknown')}")
                print(f"  Intent: {metadata.get('intent', 'unknown')}")
                print(f"  Stages: {', '.join(metadata.get('stages', []))}")
                print(f"  Tool Calls: {len(self.last_ledger)}")
                conf = metadata.get("confidence", 0.0)
                try:
                    conf_str = f"{float(conf):.2f}"
                except (TypeError, ValueError):
                    conf_str = str(conf)
                print(f"  Confidence: {conf_str}")
                print(f"  Time: {elapsed:.2f}s")
                if metadata.get("validation_errors"):
                    print(f"  Validation Errors: {len(metadata['validation_errors'])}")
                print(f"{'─'*60}\n")

                # Add to history
                self.history.append({"user": user_input, "assistant": result.get("answer", "")})

        finally:
            self.stop()
            print("Goodbye!")


def main():
    """Entry point."""
    import argparse

    parser = argparse.ArgumentParser(description="Opcenter Assistant MVP")
    parser.add_argument(
        "--mode",
        choices=["single", "multi"],
        default="single",
        help="Agent",
    )
    args = parser.parse_args()

    cli = CLI(agent_mode=args.mode)
    cli.run()


if __name__ == "__main__":
    main()
