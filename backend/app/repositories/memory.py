from sqlalchemy.orm import Session
from sqlalchemy import or_
from app.models.memory import MemoryModel
from typing import List, Optional
from datetime import datetime, timezone

def utc_now():
    return datetime.now(timezone.utc)

class MemoryRepository:
    def __init__(self, db: Session):
        self.db = db

    def create(self, memory: MemoryModel) -> MemoryModel:
        self.db.add(memory)
        self.db.commit()
        self.db.refresh(memory)
        return memory

    def get_by_id(self, memory_id: str, user_id: str) -> Optional[MemoryModel]:
        return self.db.query(MemoryModel).filter(
            MemoryModel.id == memory_id,
            MemoryModel.user_id == user_id,
            MemoryModel.is_active == True
        ).first()

    def update(self, memory: MemoryModel) -> MemoryModel:
        self.db.commit()
        self.db.refresh(memory)
        return memory

    def deactivate(self, memory: MemoryModel):
        memory.is_active = False
        self.db.commit()

    def deactivate_all(self, user_id: str):
        self.db.query(MemoryModel).filter(MemoryModel.user_id == user_id).update({"is_active": False})
        self.db.commit()

    def search(self, user_id: str, query: Optional[str], categories: Optional[List[str]], limit: int) -> List[MemoryModel]:
        q = self.db.query(MemoryModel).filter(
            MemoryModel.user_id == user_id,
            MemoryModel.is_active == True
        )
        if categories:
            q = q.filter(MemoryModel.category.in_(categories))
        if query:
            search_term = f"%{query.lower()}%"
            q = q.filter(MemoryModel.fact.ilike(search_term))
        return q.order_by(MemoryModel.importance.desc(), MemoryModel.updated_at.desc()).limit(limit).all()

    def find_potential_duplicates(self, user_id: str, category: str, fact: str) -> List[MemoryModel]:
        # Simple deterministic duplicate matching for MVP: same category and word overlap
        q = self.db.query(MemoryModel).filter(
            MemoryModel.user_id == user_id,
            MemoryModel.category == category,
            MemoryModel.is_active == True
        )
        return q.all()
