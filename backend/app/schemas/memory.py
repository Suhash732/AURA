from pydantic import BaseModel, Field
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
    
    model_config = {'from_attributes': True}
