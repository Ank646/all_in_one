"""
On-premises embedding and reranking using local models.
Supports: embeddinggemma, nomic-embed-text, mxbai-embed, bge models.
"""
import asyncio
from typing import List, Dict, Any, Optional
import torch
import numpy as np
from sentence_transformers import SentenceTransformer, CrossEncoder


class OnPremEmbedder:
    """
    On-premises embedder using sentence-transformers.
    Loads model once, reuses for all embeddings.
    """

    # Model configurations
    MODEL_CONFIGS = {
        "embeddinggemma-300m": {
            "model_id": "google/embeddinggemma-300m",
            "dim": 768,
            "max_length": 2048,
            "pooling": "mean",
        },
        "nomic-embed-text-v1.5": {
            "model_id": "nomic-ai/nomic-embed-text-v1.5",
            "dim": 768,
            "max_length": 8192,
            "pooling": "mean",
            "trust_remote_code": True,
        },
        "mxbai-embed-large-v1": {
            "model_id": "mixedbread-ai/mxbai-embed-large-v1",
            "dim": 1024,
            "max_length": 512,
            "pooling": "cls",
        },
        "bge-m3": {
            "model_id": "BAAI/bge-m3",
            "dim": 1024,
            "max_length": 8192,
            "pooling": "cls",
        },
        "bge-large-en-v1.5": {
            "model_id": "BAAI/bge-large-en-v1.5",
            "dim": 1024,
            "max_length": 512,
            "pooling": "cls",
        },
        "all-mpnet-base-v2": {
            "model_id": "sentence-transformers/all-mpnet-base-v2",
            "dim": 768,
            "max_length": 514,
            "pooling": "mean",
        },
        "all-MiniLM-L6-v2": {
            "model_id": "sentence-transformers/all-MiniLM-L6-v2",
            "dim": 384,
            "max_length": 512,
            "pooling": "mean",
        },
    }

    def __init__(
        self,
        model_name: str = "embeddinggemma-300m",
        device: str = "cuda",
        batch_size: int = 32,
        cache_dir: str = "./models"
    ):
        self.model_name = model_name
        self.device = device if torch.cuda.is_available() else "cpu"
        self.batch_size = batch_size
        self.cache_dir = cache_dir

        if model_name not in self.MODEL_CONFIGS:
            raise ValueError(f"Unknown model: {model_name}. Available: {list(self.MODEL_CONFIGS.keys())}")

        self.config = self.MODEL_CONFIGS[model_name]
        self._model = None
        self._dim = self.config["dim"]

    def _load_model(self):
        """Lazy load the model."""
        if self._model is not None:
            return

        model_id = self.config["model_id"]
        kwargs = {"cache_dir": self.cache_dir}

        if self.config.get("trust_remote_code"):
            kwargs["trust_remote_code"] = True

        print(f"Loading embedding model: {model_id} on {self.device}...")

        # Use SentenceTransformer for easy pooling
        self._model = SentenceTransformer(model_id, device=self.device, **kwargs)
        self._model.max_seq_length = self.config["max_length"]

        print(f"Model loaded: {self._dim} dimensions")

    @property
    def dim(self) -> int:
        return self._dim

    def embed(self, text: str) -> List[float]:
        """Embed a single text."""
        return self.embed_batch([text])[0]

    def embed_batch(self, texts: List[str]) -> List[List[float]]:
        """Embed multiple texts efficiently."""
        self._load_model()

        # Handle empty
        if not texts:
            return []

        # Encode with SentenceTransformer (handles batching, pooling, normalization)
        embeddings = self._model.encode(
            texts,
            batch_size=self.batch_size,
            convert_to_numpy=True,
            normalize_embeddings=True,
            show_progress_bar=len(texts) > 10
        )

        return embeddings.tolist()

    async def aembed(self, text: str) -> List[float]:
        """Async embed single text."""
        loop = asyncio.get_event_loop()
        return await loop.run_in_executor(None, self.embed, text)

    async def aembed_batch(self, texts: List[str]) -> List[List[float]]:
        """Async embed batch."""
        loop = asyncio.get_event_loop()
        return await loop.run_in_executor(None, self.embed_batch, texts)


class OnPremReranker:
    """
    On-premises reranker using CrossEncoder.
    Takes (query, document) pairs and returns relevance scores.
    """

    RERANKER_CONFIGS = {
        "mxbai-rerank-large-v1": {
            "model_id": "mixedbread-ai/mxbai-rerank-large-v1",
            "max_length": 512,
        },
        "bge-reranker-large": {
            "model_id": "BAAI/bge-reranker-large",
            "max_length": 512,
        },
    }

    def __init__(
        self,
        model_name: str = "mxbai-rerank-large-v1",
        device: str = "cuda",
        batch_size: int = 16,
        cache_dir: str = "./models"
    ):
        self.model_name = model_name
        self.device = device if torch.cuda.is_available() else "cpu"
        self.batch_size = batch_size
        self.cache_dir = cache_dir

        if model_name not in self.RERANKER_CONFIGS:
            raise ValueError(f"Unknown reranker: {model_name}")

        self.config = self.RERANKER_CONFIGS[model_name]
        self._model = None

    def _load_model(self):
        if self._model is not None:
            return

        print(f"Loading reranker: {self.config['model_id']} on {self.device}...")
        self._model = CrossEncoder(
            self.config["model_id"],
            device=self.device,
            max_length=self.config["max_length"],
            cache_dir=self.cache_dir
        )
        print("Reranker loaded")

    def rerank(
        self,
        query: str,
        documents: List[str],
        top_k: int = None
    ) -> List[Dict[str, Any]]:
        """
        Rerank documents by relevance to query.
        Returns list of {index, score, document} sorted by score desc.
        """
        self._load_model()

        if not documents:
            return []

        # Create pairs
        pairs = [(query, doc) for doc in documents]

        # Score all pairs
        scores = self._model.predict(
            pairs,
            batch_size=self.batch_size,
            convert_to_numpy=True,
            show_progress_bar=len(pairs) > 10
        )

        # Sort by score
        ranked = sorted(
            enumerate(scores),
            key=lambda x: x[1],
            reverse=True
        )

        results = []
        for idx, score in ranked:
            results.append({
                "index": idx,
                "score": float(score),
                "document": documents[idx]
            })

        if top_k:
            results = results[:top_k]

        return results

    async def arerank(
        self,
        query: str,
        documents: List[str],
        top_k: int = None
    ) -> List[Dict[str, Any]]:
        loop = asyncio.get_event_loop()
        return await loop.run_in_executor(None, self.rerank, query, documents, top_k)


# ============================================================================
# Factory functions for easy setup
# ============================================================================

def create_embedder(config: Dict[str, Any]) -> OnPremEmbedder:
    """Create embedder from config."""
    rag_config = config.get("rag", {})
    model_name = rag_config.get("embedder_model", "embeddinggemma-300m")
    device = rag_config.get("embedder_device", "cuda")
    batch_size = rag_config.get("embedder_batch_size", 32)
    cache_dir = rag_config.get("model_cache_dir", "./models")

    return OnPremEmbedder(
        model_name=model_name,
        device=device,
        batch_size=batch_size,
        cache_dir=cache_dir
    )


def create_reranker(config: Dict[str, Any]) -> OnPremReranker:
    """Create reranker from config."""
    rag_config = config.get("rag", {})
    model_name = rag_config.get("reranker_model", "mxbai-rerank-large-v1")
    device = rag_config.get("reranker_device", "cuda")
    batch_size = rag_config.get("reranker_batch_size", 16)
    cache_dir = rag_config.get("model_cache_dir", "./models")

    return OnPremReranker(
        model_name=model_name,
        device=device,
        batch_size=batch_size,
        cache_dir=cache_dir
    )