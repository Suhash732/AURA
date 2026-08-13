import time
from typing import List
from app.core.config import settings
from app.schemas.memory import MemoryResponse

class RelevanceScorer:
    def __init__(self):
        pass
        
    def _normalize(self, text: str) -> set:
        if not text: return set()
        words = text.lower().replace(".", "").replace(",", "").replace("?", "").split()
        stop_words = {"the", "a", "an", "is", "are", "was", "were", "to", "for", "with", "my", "i", "me"}
        return set(words) - stop_words

    def score_memory(self, query: str, memory: MemoryResponse) -> float:
        if not query:
            return memory.importance * settings.WEIGHT_IMPORTANCE + memory.confidence * settings.WEIGHT_CONFIDENCE
            
        q_words = self._normalize(query)
        m_words = self._normalize(memory.fact)
        
        # Keyword overlap
        if not q_words or not m_words:
            overlap_score = 0.0
        else:
            intersection = q_words.intersection(m_words)
            overlap_score = len(intersection) / len(q_words)
            
        # Importance and confidence
        importance_score = memory.importance
        confidence_score = memory.confidence
        
        # Recency (decay over 30 days)
        age_seconds = time.time() - memory.updated_at.timestamp()
        days_old = age_seconds / (24 * 3600)
        recency_score = max(0.0, 1.0 - (days_old / 30.0))
        
        relevance = (
            overlap_score * settings.WEIGHT_KEYWORD +
            importance_score * settings.WEIGHT_IMPORTANCE +
            confidence_score * settings.WEIGHT_CONFIDENCE +
            recency_score * settings.WEIGHT_RECENCY
        )
        
        return min(1.0, max(0.0, relevance))
