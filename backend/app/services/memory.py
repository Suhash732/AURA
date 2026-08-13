from sqlalchemy.orm import Session
from app.repositories.memory import MemoryRepository
from app.models.memory import MemoryModel
from app.schemas.memory import MemoryCreate, MemoryUpdate, MemoryResponse
from typing import List, Optional, Tuple

def compute_similarity(fact1: str, fact2: str) -> float:
    # Extremely basic token similarity for MVP duplicate detection
    words1 = set(fact1.lower().split())
    words2 = set(fact2.lower().split())
    if not words1 or not words2: return 0.0
    intersection = words1.intersection(words2)
    return len(intersection) / max(len(words1), len(words2))

class MemoryService:
    def __init__(self, db: Session):
        self.repo = MemoryRepository(db)

    def create_memory(self, user_id: str, data: MemoryCreate) -> Tuple[MemoryResponse, str]:
        # Duplicate / Conflict detection
        candidates = self.repo.find_potential_duplicates(user_id, data.category.value, data.fact)
        for cand in candidates:
            sim = compute_similarity(cand.fact, data.fact)
            if sim > 0.8:
                # Strong duplicate -> ignore or update timestamp
                return MemoryResponse.model_validate(cand), "duplicate_ignored"
            elif sim > 0.4:
                # Potential conflict / update -> deactivate old, insert new
                self.repo.deactivate(cand)
                break
                
        mem = MemoryModel(
            user_id=user_id,
            fact=data.fact,
            category=data.category.value,
            confidence=data.confidence,
            source=data.source.value,
            importance=data.importance
        )
        created = self.repo.create(mem)
        return MemoryResponse.model_validate(created), "created"

    def get_memory(self, user_id: str, memory_id: str) -> Optional[MemoryResponse]:
        mem = self.repo.get_by_id(memory_id, user_id)
        if mem:
            return MemoryResponse.model_validate(mem)
        return None

    def update_memory(self, user_id: str, memory_id: str, data: MemoryUpdate) -> Optional[MemoryResponse]:
        mem = self.repo.get_by_id(memory_id, user_id)
        if not mem: return None
        if data.fact is not None: mem.fact = data.fact
        if data.category is not None: mem.category = data.category.value
        if data.confidence is not None: mem.confidence = data.confidence
        if data.importance is not None: mem.importance = data.importance
        updated = self.repo.update(mem)
        return MemoryResponse.model_validate(updated)

    def delete_memory(self, user_id: str, memory_id: str) -> bool:
        mem = self.repo.get_by_id(memory_id, user_id)
        if not mem: return False
        self.repo.deactivate(mem)
        return True

    def delete_all_memories(self, user_id: str):
        self.repo.deactivate_all(user_id)

    def search_memories(self, user_id: str, query: Optional[str] = None, categories: Optional[List[str]] = None, limit: int = 5) -> List[MemoryResponse]:
        mems = self.repo.search(user_id, query, categories, limit)
        return [MemoryResponse.model_validate(m) for m in mems]
