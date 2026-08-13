import os
import shutil

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(root_dir)

# 1. Update requirements.txt
with open("requirements.txt", "a") as f:
    f.write("sqlalchemy>=2.0.29\n")

# 2. Database Core Setup
os.makedirs("app/core", exist_ok=True)
with open("app/core/database.py", "w") as f:
    f.write("""from sqlalchemy import create_engine
from sqlalchemy.orm import declarative_base, sessionmaker
import os

# SQLite database file path safely inside the backend directory, out of generated code
DATABASE_URL = "sqlite:///./aura_dev.db"

engine = create_engine(
    DATABASE_URL, connect_args={"check_same_thread": False}
)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

Base = declarative_base()

def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
""")

# 3. Memory Models
os.makedirs("app/models", exist_ok=True)
with open("app/models/memory.py", "w") as f:
    f.write("""from sqlalchemy import Column, String, Float, Boolean, DateTime, Index
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class MemoryModel(Base):
    __tablename__ = "memories"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    fact = Column(String, nullable=False)
    category = Column(String, nullable=False, index=True)
    confidence = Column(Float, nullable=False, default=1.0)
    source = Column(String, nullable=False)
    importance = Column(Float, nullable=False, default=0.5)
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now, index=True)
    last_accessed_at = Column(DateTime(timezone=True), default=utc_now)
    is_active = Column(Boolean, default=True, index=True)
    metadata_json = Column(String, nullable=True) # JSON serialized string for simplicity
""")

# 4. Memory Schemas
os.makedirs("app/schemas", exist_ok=True)
with open("app/schemas/memory.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field
from typing import Optional, List
from enum import Enum
from datetime import datetime

class MemoryCategory(str, Enum):
    PERSONAL = "PERSONAL"
    PREFERENCE = "PREFERENCE"
    WORK = "WORK"
    EDUCATION = "EDUCATION"
    PROJECT = "PROJECT"
    FAMILY = "FAMILY"
    ROUTINE = "ROUTINE"
    GOAL = "GOAL"
    COMMUNICATION = "COMMUNICATION"
    DEVICE = "DEVICE"
    OTHER = "OTHER"

class MemorySource(str, Enum):
    USER_EXPLICIT = "USER_EXPLICIT"
    AI_INFERRED = "AI_INFERRED"
    SYSTEM = "SYSTEM"
    IMPORTED = "IMPORTED"

class MemoryCreate(BaseModel):
    fact: str = Field(..., min_length=1, max_length=1000)
    category: MemoryCategory
    confidence: float = Field(..., ge=0.0, le=1.0)
    source: MemorySource = MemorySource.AI_INFERRED
    importance: float = Field(0.5, ge=0.0, le=1.0)

class MemoryUpdate(BaseModel):
    fact: Optional[str] = Field(None, min_length=1, max_length=1000)
    category: Optional[MemoryCategory] = None
    confidence: Optional[float] = Field(None, ge=0.0, le=1.0)
    importance: Optional[float] = Field(None, ge=0.0, le=1.0)

class MemorySearchRequest(BaseModel):
    query: Optional[str] = None
    categories: Optional[List[MemoryCategory]] = None
    limit: int = Field(5, ge=1, le=50)

class MemoryResponse(BaseModel):
    id: str
    fact: str
    category: MemoryCategory
    confidence: float
    source: MemorySource
    importance: float
    created_at: datetime
    updated_at: datetime
    
    class Config:
        from_attributes = True
""")

# 5. Memory Repository
os.makedirs("app/repositories", exist_ok=True)
with open("app/repositories/memory.py", "w") as f:
    f.write("""from sqlalchemy.orm import Session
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
""")

# 6. Memory Service
os.makedirs("app/services", exist_ok=True)
with open("app/services/memory.py", "w") as f:
    f.write("""from sqlalchemy.orm import Session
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
""")

# 7. Memory API Router
os.makedirs("app/api/routers", exist_ok=True)
with open("app/api/routers/memory.py", "w") as f:
    f.write("""from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.memory import MemoryCreate, MemoryUpdate, MemoryResponse, MemorySearchRequest
from app.services.memory import MemoryService
from typing import List

router = APIRouter(prefix="/memory", tags=["memory"])

# MOCK USER ID FOR DEVELOPMENT (as required by prompt)
MOCK_USER_ID = "dev_user_001"

@router.post("", response_model=MemoryResponse)
def create_memory(data: MemoryCreate, db: Session = Depends(get_db)):
    svc = MemoryService(db)
    mem, _ = svc.create_memory(MOCK_USER_ID, data)
    return mem

@router.get("/{memory_id}", response_model=MemoryResponse)
def get_memory(memory_id: str, db: Session = Depends(get_db)):
    svc = MemoryService(db)
    mem = svc.get_memory(MOCK_USER_ID, memory_id)
    if not mem:
        raise HTTPException(status_code=404, detail="Memory not found")
    return mem

@router.put("/{memory_id}", response_model=MemoryResponse)
def update_memory(memory_id: str, data: MemoryUpdate, db: Session = Depends(get_db)):
    svc = MemoryService(db)
    mem = svc.update_memory(MOCK_USER_ID, memory_id, data)
    if not mem:
        raise HTTPException(status_code=404, detail="Memory not found")
    return mem

@router.delete("/{memory_id}")
def delete_memory(memory_id: str, db: Session = Depends(get_db)):
    svc = MemoryService(db)
    success = svc.delete_memory(MOCK_USER_ID, memory_id)
    if not success:
        raise HTTPException(status_code=404, detail="Memory not found")
    return {"status": "success"}

@router.post("/delete-all")
def delete_all_memories(db: Session = Depends(get_db)):
    # HIGH RISK - requires confirmation in capability gateway, but API exposes it directly for dev
    svc = MemoryService(db)
    svc.delete_all_memories(MOCK_USER_ID)
    return {"status": "success"}

@router.post("/search", response_model=List[MemoryResponse])
def search_memories(req: MemorySearchRequest, db: Session = Depends(get_db)):
    svc = MemoryService(db)
    cats = [c.value for c in req.categories] if req.categories else None
    return svc.search_memories(MOCK_USER_ID, req.query, cats, req.limit)
""")

# 8. Main API update
with open("app/main.py", "w") as f:
    f.write("""from fastapi import FastAPI
from app.api.routers import orchestrator, memory
from app.core.database import engine, Base

# Create database tables
Base.metadata.create_all(bind=engine)

app = FastAPI(title="AURA AI Backend")

app.include_router(orchestrator.router)
app.include_router(memory.router)

@app.get("/health")
def health_check():
    return {"status": "ok"}
""")

print("Database and Memory Backend Scaffolded successfully.")
