#!/usr/bin/env python3

import sys
from pathlib import Path

# Add src to path
sys.path.insert(0, str(Path(__file__).parent.parent / "src"))

from opcenter_mvp.llm import call_llm, LLMGateway


def test_plain_call():
    """Test a simple plain call without tools."""
    print("=" * 60)
    print("TEST 1: Plain call (no tools)")
    print("=" * 60)

    messages = [{"role": "user", "content": "Say 'hello world' and nothing else."}]

    try:
        result = call_llm(messages, max_tokens=50)
        print(f"[OK] Success")
        print(f"  Content: {result.content!r}")
        print(f"  Finish reason: {result.finish_reason}")
        print(f"  Usage: {result.usage}")
        print(f"  Tool calls: {result.tool_calls}")
        return True
    except Exception as e:
        print(f"[FAIL] Failed: {e}")
        return False


def test_tool_call_native():
    """Test a call with a dummy tool in native mode."""
    print("\n" + "=" * 60)
    print("TEST 2: Tool call (native mode)")
    print("=" * 60)

    tools = [{
        "name": "dummy_tool",
        "description": "A dummy tool for testing",
        "parameters": {
            "type": "object",
            "properties": {
                "value": {"type": "string", "description": "A test value"}
            },
            "required": ["value"]
        }
    }]

    messages = [{
        "role": "user",
        "content": 'Call the dummy_tool with value "test123"'
    }]

    try:
        result = call_llm(messages, tools=tools, max_tokens=200)
        print(f"[OK] Success")
        print(f"  Content: {result.content!r}")
        print(f"  Finish reason: {result.finish_reason}")
        print(f"  Tool calls: {result.tool_calls}")
        if result.tool_calls:
            tc = result.tool_calls[0]
            print(f"    Tool: {tc.get('function', {}).get('name')}")
            print(f"    Args: {tc.get('function', {}).get('arguments')}")
        return True
    except Exception as e:
        print(f"[FAIL] Failed: {e}")
        return False


def test_tool_call_prompted():
    """Test a call with a dummy tool in prompted mode."""
    print("\n" + "=" * 60)
    print("TEST 3: Tool call (prompted mode)")
    print("=" * 60)

    tools = [{
        "name": "dummy_tool",
        "description": "A dummy tool for testing",
        "parameters": {
            "type": "object",
            "properties": {
                "value": {"type": "string", "description": "A test value"}
            },
            "required": ["value"]
        }
    }]

    messages = [{
        "role": "user",
        "content": 'Call the dummy_tool with value "test456"'
    }]

    # Temporarily switch to prompted mode
    gateway = LLMGateway()
    gateway.llm_cfg["tool_mode"] = "prompted"

    try:
        result = gateway.call_llm(messages, tools=tools, max_tokens=200)
        print(f"[OK] Success")
        print(f"  Content: {result.content!r}")
        print(f"  Finish reason: {result.finish_reason}")
        print(f"  Tool calls: {result.tool_calls}")
        if result.tool_calls:
            tc = result.tool_calls[0]
            print(f"    Tool: {tc.get('function', {}).get('name')}")
            print(f"    Args: {tc.get('function', {}).get('arguments')}")
        return True
    except Exception as e:
        print(f"[FAIL] Failed: {e}")
        return False


def main():
    print("LLM Gateway Smoke Test")
    print("=" * 60)

    # Check if token helper is configured
    import os
    sys.path.insert(0, str(Path(__file__).parent.parent / "src"))
    from opcenter_mvp.config import load_config
    config = load_config()
    token_helper = os.environ.get("TOKEN_HELPER_CMD")
    cfg_helper = config.get("llm_gateway", {}).get("token_helper", {})
    if not token_helper and (not cfg_helper.get("node") or not cfg_helper.get("script")):
        print("\nWARNING: Token helper not configured.")
        print("Set TOKEN_HELPER_CMD env var or configure llm_gateway.token_helper in config.yaml")
        print("\nSkipping tests that require authentication.\n")
        return 0

    results = []
    results.append(test_plain_call())
    results.append(test_tool_call_native())
    results.append(test_tool_call_prompted())

    print("\n" + "=" * 60)
    print("SUMMARY")
    print("=" * 60)
    passed = sum(results)
    total = len(results)
    print(f"Passed: {passed}/{total}")

    if passed == total:
        print("\n[OK] All tests passed!")
        print("Recommended tool_mode: native (if both work)")
        return 0
    else:
        print("\n[FAIL] Some tests failed")
        return 1


if __name__ == "__main__":
    sys.exit(main())