import os
from pathlib import Path

import pytest

from opcenter_agent.config import load_config, MCPConfig, AgentConfig
from opcenter_agent.catalog import Catalog
from opcenter_agent.mcp_client import MCPClient
from opcenter_agent.tools import ToolBox

ROOT = Path(__file__).resolve().parents[1]


def _mcp_cfg() -> MCPConfig:
    cfg = load_config(os.environ.get("OPCENTER_AGENT_CONFIG", str(ROOT / "config.yaml")))
    return cfg.mcp


@pytest.fixture(scope="session")
def mcp():
    cfg = _mcp_cfg()
    if not cfg.cwd or not Path(cfg.cwd).exists():
        pytest.skip("MCP server not configured (config.yaml mcp.cwd)")
    c = MCPClient(cfg).start()
    yield c
    c.close()


@pytest.fixture(scope="session")
def catalog():
    cfg = _mcp_cfg()
    if not cfg.sqlite_path:
        pytest.skip("no metadata sqlite")
    return Catalog.load(cfg.sqlite_path)


class Approver:
    def __init__(self):
        self.answer = False
        self.asked = []

    def __call__(self, name, args, summary):
        self.asked.append(name)
        return self.answer


@pytest.fixture()
def approver():
    return Approver()


@pytest.fixture()
def toolbox(mcp, catalog, approver):
    return ToolBox(mcp, catalog, AgentConfig(trace_dir="/tmp/opcenter_agent_traces"), approver).build()
