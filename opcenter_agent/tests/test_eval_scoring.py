from types import SimpleNamespace
import importlib.util
from pathlib import Path

spec = importlib.util.spec_from_file_location("run_eval", Path(__file__).parents[1] / "eval" / "run_eval.py")
run_eval = importlib.util.module_from_spec(spec)
spec.loader.exec_module(run_eval)


def test_scoring(catalog):
    turn = SimpleNamespace(ledger=[{"name": "validate_sql"}], answer=(
        "Uses TI_LotRacks and Container\n```sql\nSELECT c.ContainerName FROM Container c\n```"))
    case = {"must_call": ["validate_sql"], "must_mention": ["TI_LotRacks"], "sql_valid": True}
    assert run_eval.score(case, turn, catalog) == []
    case = {"must_call": ["run_sql"], "must_not_mention": ["container"]}
    assert len(run_eval.score(case, turn, catalog)) == 2


def test_golden_file_parses():
    import yaml
    cases = yaml.safe_load((Path(__file__).parents[1] / "eval" / "golden.yaml").read_text())["cases"]
    assert len(cases) >= 10 and len({c["id"] for c in cases}) == len(cases)
