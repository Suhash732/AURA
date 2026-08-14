from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.memory import MemoryCreate, MemoryUpdate, MemoryResponse, MemorySearchRequest
from app.services.memory import MemoryService
from app.api.dependencies import get_current_user_id
from typing import List

router = APIRouter(prefix="/memory", tags=["memory"])


@router.post("", response_model=MemoryResponse)
def create_memory(data: MemoryCreate, db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    svc = MemoryService(db)
    mem, _ = svc.create_memory(user_id, data)
    return mem

@router.get("/{memory_id}", response_model=MemoryResponse)
def get_memory(memory_id: str, db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    svc = MemoryService(db)
    mem = svc.get_memory(user_id, memory_id)
    if not mem:
        raise HTTPException(status_code=404, detail="Memory not found")
    return mem

@router.put("/{memory_id}", response_model=MemoryResponse)
def update_memory(memory_id: str, data: MemoryUpdate, db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    svc = MemoryService(db)
    mem = svc.update_memory(user_id, memory_id, data)
    if not mem:
        raise HTTPException(status_code=404, detail="Memory not found")
    return mem

@router.delete("/{memory_id}")
def delete_memory(memory_id: str, db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    svc = MemoryService(db)
    success = svc.delete_memory(user_id, memory_id)
    if not success:
        raise HTTPException(status_code=404, detail="Memory not found")
    return {"status": "success"}

@router.post("/delete-all")
def delete_all_memories(db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    # HIGH RISK - requires confirmation in capability gateway, but API exposes it directly for dev
    svc = MemoryService(db)
    svc.delete_all_memories(user_id)
    return {"status": "success"}

@router.post("/search", response_model=List[MemoryResponse])
def search_memories(req: MemorySearchRequest, db: Session = Depends(get_db), user_id: str = Depends(get_current_user_id)):
    svc = MemoryService(db)
    cats = [c.value for c in req.categories] if req.categories else None
    return svc.search_memories(user_id, req.query, cats, req.limit)
