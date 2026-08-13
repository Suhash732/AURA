from fastapi import APIRouter, Depends, HTTPException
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
