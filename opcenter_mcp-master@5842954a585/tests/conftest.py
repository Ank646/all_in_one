"""Shared pytest fixtures: `db` opens the Designer metadata SQLite export."""
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "src"))


@pytest.fixture(scope="session")
def db():
    from opcenter_mcp import Database
    path = ROOT / "data" / "database" / "InSiteSemi.sqlite"
    if not path.exists():
        path = ROOT / "InSiteSemi.sqlite"
    if not path.exists():
        pytest.skip("InSiteSemi.sqlite not found (run the MDB -> SQLite conversion first)")
    (ROOT / "test_output").mkdir(exist_ok=True)
    with Database(str(path)) as d:
        yield d
