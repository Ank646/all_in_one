#!/usr/bin/env python
"""Test single query with LLM Orchestrator."""
import asyncio
import logging
import sys

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s | %(levelname)-8s | %(name)s | %(message)s'
)

async def test_single():
    """Test the LLM orchestrator with a single query."""

    from opcenter_v2.pipeline.llm_orchestrator import get_llm_orchestrator

    orchestrator = get_llm_orchestrator()

    query = "give me the query to find which container is in which rack"
    print(f"QUERY: {query}")

    try:
        answer = await asyncio.wait_for(
            orchestrator.investigate(query),
            timeout=120.0
        )
        print(f"\nANSWER:\n{answer.answer_markdown}")
        print(f"\nConfidence: {answer.confidence:.0%}")
        print(f"Orchestrator: {answer.metadata.get('orchestrator', 'unknown')}")
    except asyncio.TimeoutError:
        print("TIMEOUT - took too long")
    except Exception as e:
        print(f"ERROR: {e}")
        import traceback
        traceback.print_exc()

if __name__ == "__main__":
    asyncio.run(test_single())