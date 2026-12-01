"""
Opcenter Assistant V2 - Main Entry Point
Deterministic, evidence-based Opcenter engineering assistant.
"""
import asyncio
import logging
import sys
from typing import Optional

import typer
from rich.console import Console
from rich.markdown import Markdown
from rich.panel import Panel
from rich.table import Table

from opcenter_v2.config import load_settings
from opcenter_v2.pipeline import get_pipeline, OpcenterPipeline, process_query
from opcenter_v2.domain.models import ConversationContext, FinalAnswer

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(levelname)-8s | %(name)s | %(message)s",
    datefmt="%H:%M:%S",
)
logger = logging.getLogger(__name__)

app = typer.Typer(
    name="opcenter-v2",
    help="Opcenter Assistant V2 - Deterministic, evidence-based Opcenter engineering assistant",
    add_completion=False,
)

console = Console()


@app.command()
def ask(
    question: str = typer.Argument(..., help="Question to ask"),
    verbose: bool = typer.Option(False, "-v", "--verbose", help="Show detailed output"),
    trace: bool = typer.Option(False, "-t", "--trace", help="Show execution trace"),
):
    """Ask a question to the Opcenter Assistant."""
    asyncio.run(_ask_question(question, verbose, trace))


async def _ask_question(question: str, verbose: bool, trace: bool):
    """Process a question and display the answer."""
    console.print(Panel(f"[bold cyan]Question:[/bold cyan] {question}", expand=False))

    pipeline = get_pipeline()
    context = ConversationContext()

    try:
        with console.status("[bold green]Processing...[/bold green]", spinner="dots"):
            answer = await pipeline.process(question, context)

        # Display answer (only once)
        console.print()
        console.print(Markdown(answer.answer_markdown))

        # Show metadata if verbose
        if verbose:
            console.print()
            _print_metadata(answer, pipeline.get_metrics())

        # Show trace if requested
        if trace:
            console.print()
            _print_trace(pipeline, answer.metadata.get("trace_id", ""))

    except Exception as e:
        console.print(f"[bold red]Error:[/bold red] {e}")
        if verbose:
            import traceback
            console.print(traceback.format_exc())
        sys.exit(1)


def _print_metadata(answer: FinalAnswer, metrics: Dict):
    """Print answer metadata and metrics."""
    table = Table(title="Answer Metadata")
    table.add_column("Property", style="cyan")
    table.add_column("Value", style="white")

    table.add_row("Intent", answer.metadata.get("intent", "unknown"))
    table.add_row("Confidence", f"{answer.confidence:.0%}")
    table.add_row("Evidence Records", str(answer.metadata.get("evidence_count", 0)))
    table.add_row("Validation Passed", str(answer.metadata.get("validation_passed", False)))
    table.add_row("Gaps", str(answer.metadata.get("gaps_count", 0)))
    table.add_row("MCP Calls", str(metrics.get("mcp_calls", 0)))
    table.add_row("LLM Calls", str(metrics.get("llm_calls", 0)))
    table.add_row("Total Latency", f"{metrics.get('total_latency_ms', 0):.0f}ms")

    console.print(table)


def _print_trace(pipeline: OpcenterPipeline, trace_id: str):
    """Print execution trace."""
    trace = pipeline.get_trace(trace_id)
    if not trace.get("spans"):
        console.print("[yellow]No trace data available[/yellow]")
        return

    table = Table(title=f"Execution Trace ({trace_id})")
    table.add_column("Operation", style="cyan")
    table.add_column("Duration (ms)", style="white")
    table.add_column("Status", style="white")
    table.add_column("Tags", style="dim")

    for span in trace["spans"]:
        tags_str = ", ".join(f"{k}={v}" for k, v in span.get("tags", {}).items())
        status_color = "green" if span["status"] == "ok" else "red"
        table.add_row(
            span["operation"],
            f"{span.get('duration_ms', 0):.1f}",
            f"[{status_color}]{span['status']}[/{status_color}]",
            tags_str,
        )

    console.print(table)
    console.print(f"Total: {trace['summary']['total_duration_ms']:.1f}ms")


@app.command()
def interactive():
    """Start interactive REPL session."""
    console.print(Panel(
        "[bold]Opcenter Assistant V2 - Interactive Mode[/bold]\n"
        "Type your questions. Use 'exit' or 'quit' to leave.\n"
        "Commands: /metrics, /trace, /clear, /help",
        expand=False
    ))

    pipeline = get_pipeline()
    context = ConversationContext()
    show_trace = False

    while True:
        try:
            question = console.input("\n[bold cyan]❯[/bold cyan] ").strip()

            if not question:
                continue

            if question.lower() in ("exit", "quit"):
                break

            if question == "/metrics":
                _print_metrics(pipeline.get_metrics())
                continue

            if question == "/trace":
                show_trace = not show_trace
                console.print(f"[green]Trace display: {'ON' if show_trace else 'OFF'}[/green]")
                continue

            if question == "/clear":
                context = ConversationContext()
                console.print("[green]Context cleared[/green]")
                continue

            if question == "/help":
                _print_help()
                continue

            # Process question
            asyncio.run(_process_interactive(question, pipeline, context, show_trace))

        except KeyboardInterrupt:
            break
        except EOFError:
            break

    console.print("\n[bold]Goodbye![/bold]")


async def _process_interactive(question: str, pipeline: OpcenterPipeline, context: ConversationContext, show_trace: bool):
    """Process a question in interactive mode."""
    try:
        with console.status("[bold green]Processing...[/bold green]", spinner="dots"):
            answer = await pipeline.process(question, context)

        console.print()
        console.print(Markdown(answer.answer_markdown))

        if show_trace:
            _print_trace(pipeline, "")

    except Exception as e:
        console.print(f"[bold red]Error:[/bold red] {e}")


def _print_metrics(metrics: Dict):
    """Print metrics table."""
    table = Table(title="Pipeline Metrics")
    table.add_column("Metric", style="cyan")
    table.add_column("Value", style="white")

    for key, value in metrics.items():
        if isinstance(value, float):
            table.add_row(key, f"{value:.2f}")
        else:
            table.add_row(key, str(value))

    console.print(table)


def _print_help():
    """Print help text."""
    console.print(Panel(
        "[bold]Commands:[/bold]\n"
        "  /metrics  - Show pipeline metrics\n"
        "  /trace    - Toggle trace display\n"
        "  /clear    - Clear conversation context\n"
        "  /help     - Show this help\n"
        "  exit/quit - Exit interactive mode\n\n"
        "[bold]Example Questions:[/bold]\n"
        "  What is the Container CDO?\n"
        "  Show me Container fields\n"
        "  What happens when Container is initialized?\n"
        "  Where is Container.CurrentStatus stored in database?\n"
        "  Explain MoveIn_Execute CLF\n"
        "  How to use TI_RackIn API?\n"
        "  Find all CLFs that call GetContainer",
        expand=False
    ))


@app.command()
def test(
    query: Optional[str] = typer.Argument(None, help="Specific query to test"),
    all_tests: bool = typer.Option(False, "--all", help="Run all test queries"),
):
    """Run test queries."""
    test_queries = [
        "What is the Container CDO?",
        "Show me Container fields",
        "What happens when Container is initialized?",
        "Where is Container.CurrentStatus stored in database?",
        "Explain MoveIn_Execute CLF",
        "How to use TI_RackIn API?",
        "Find all CLFs that call GetContainer",
    ]

    if query:
        test_queries = [query]

    if all_tests:
        test_queries = [
            "What is the Container CDO?",
            "What is the parent of Container?",
            "Show me Container fields",
            "What are Container methods?",
            "What happens when Container is initialized?",
            "What happens when MoveIn executes?",
            "Where is Container.CurrentStatus stored?",
            "Where is Carrier.SlotQty stored?",
            "Explain ContainerMaint_Initialize CLF",
            "Explain MoveIn_Execute CLF",
            "What functions does MoveIn_Execute call?",
            "How to use TI_RackIn API?",
            "How to use TI_RackOut API?",
            "Find all CLFs that call GetContainer",
            "Find all CLFs that call setfieldex",
            "Search for SlotQty in CLF code",
            "Show Container table schema",
            "List all Rack APIs",
        ]

    pipeline = get_pipeline()
    context = ConversationContext()

    console.print(f"[bold]Running {len(test_queries)} test queries...[/bold]\n")

    results = []
    for i, q in enumerate(test_queries, 1):
        console.print(f"[cyan]Test {i}/{len(test_queries)}:[/cyan] {q}")
        try:
            answer = asyncio.run(pipeline.process(q, context))
            status = "✅ PASS" if answer.confidence > 0.5 else "⚠️ LOW CONFIDENCE"
            console.print(f"  {status} (confidence: {answer.confidence:.0%})")
            results.append((q, True, answer.confidence))
        except Exception as e:
            console.print(f"  ❌ FAIL: {e}")
            results.append((q, False, 0.0))

    # Summary
    console.print("\n[bold]Summary:[/bold]")
    passed = sum(1 for _, ok, _ in results if ok)
    console.print(f"Passed: {passed}/{len(results)}")
    avg_conf = sum(c for _, _, c in results) / len(results) if results else 0
    console.print(f"Average confidence: {avg_conf:.0%}")


@app.command()
def serve(
    host: str = typer.Option("0.0.0.0", help="Host to bind"),
    port: int = typer.Option(8000, help="Port to bind"),
):
    """Start FastAPI server (not implemented yet)."""
    console.print("[yellow]Server mode not yet implemented[/yellow]")
    console.print("Use 'opcenter-v2 interactive' for REPL or 'opcenter-v2 ask \"question\"' for single query")


def main():
    """Main entry point."""
    app()


if __name__ == "__main__":
    main()