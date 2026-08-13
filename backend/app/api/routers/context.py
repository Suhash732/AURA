from fastapi import APIRouter, Depends
from pydantic import BaseModel
from typing import List, Dict
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.context.service import ContextEngineService

router = APIRouter(prefix="/context", tags=["Context Engine"])

class ContextPreviewRequest(BaseModel):
    user_id: str
    message: str
    recent_messages: List[Dict[str, str]] = []

@router.post("/preview")
def preview_context(req: ContextPreviewRequest, db: Session = Depends(get_db)):
    svc = ContextEngineService(db)
    return svc.preview_context(req.user_id, req.message, req.recent_messages)
