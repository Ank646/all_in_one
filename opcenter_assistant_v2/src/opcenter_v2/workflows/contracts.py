"""
Answer Contract Loader for Opcenter Assistant V2.
Loads and validates answer contracts from YAML.
"""
import logging
import yaml
from pathlib import Path
from typing import Any, Dict, List, Optional

from opcenter_v2.config import get_answer_contracts_dir
from opcenter_v2.domain.models import AnswerContract, IntentType

logger = logging.getLogger(__name__)


class AnswerContractLoader:
    """Loads and manages answer contracts."""

    def __init__(self):
        self._contracts: Dict[str, AnswerContract] = {}
        self._intent_to_contract: Dict[str, str] = {}
        self._load_all_contracts()

    def _load_all_contracts(self):
        """Load all YAML answer contracts from config/answer_contracts."""
        contracts_dir = get_answer_contracts_dir()
        if not contracts_dir.exists():
            logger.warning(f"Answer contracts directory not found: {contracts_dir}")
            return

        for yaml_file in contracts_dir.glob("*.yaml"):
            try:
                with open(yaml_file, "r") as f:
                    data = yaml.safe_load(f)
                name = data.get("name") or yaml_file.stem
                contract = AnswerContract(**data)
                self._contracts[name] = contract
                for intent in contract.intent_types:
                    self._intent_to_contract[intent.value] = name
                logger.debug(f"Loaded answer contract: {name}")
            except Exception as e:
                logger.error(f"Failed to load answer contract {yaml_file}: {e}")

        logger.info(f"Loaded {len(self._contracts)} answer contracts")

    def get_contract(self, name: str) -> Optional[AnswerContract]:
        """Get a contract by name."""
        return self._contracts.get(name)

    def get_contract_for_intent(self, intent: IntentType) -> Optional[AnswerContract]:
        """Get the contract for a specific intent."""
        contract_name = self._intent_to_contract.get(intent.value)
        if contract_name:
            return self._contracts.get(contract_name)
        return None

    def list_contracts(self) -> List[str]:
        """List all contract names."""
        return list(self._contracts.keys())


# Global instance
_contract_loader: Optional[AnswerContractLoader] = None


def get_contract_loader() -> AnswerContractLoader:
    """Get global answer contract loader."""
    global _contract_loader
    if _contract_loader is None:
        _contract_loader = AnswerContractLoader()
    return _contract_loader