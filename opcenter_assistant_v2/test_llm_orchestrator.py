#!/usr/bin/env python
"""Test script for LLM Orchestrator."""
import asyncio
import logging
import sys

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s | %(levelname)-8s | %(name)s | %(message)s'
)

async def test_llm_orchestrator():
    """Test the LLM orchestrator with various queries."""

    # Import after logging is set up
    from opcenter_v2.pipeline.llm_orchestrator import get_llm_orchestrator

    orchestrator = get_llm_orchestrator()

    test_queries = [
        "give me the query to find which container is in which rack",
        "what fields does Container have",
        "what happens when Container Initialize event fires",
        "show me MoveIn_Execute CLF",
        "how does CurrentStatus field map to database for Container",
    ]

    for query in test_queries:
        print(f"\n{'='*80}")
        print(f"QUERY: {query}")
        print(f"{'='*80}")

        try:
            answer = await orchestrator.investigate(query)
            print(f"\nANSWER:\n{answer.answer_markdown}")
            print(f"\nConfidence: {answer.confidence:.0%}")
            print(f"Orchestrator: {answer.metadata.get('orchestrator', 'unknown')}")
        except Exception as e:
            print(f"ERROR: {e}")
            import traceback
            traceback.print_exc()

if __name__ == "__main__":
    asyncio.run(test_llm_orchestrator())