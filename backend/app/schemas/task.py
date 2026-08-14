from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime

class TaskCreate(BaseModel):
    title: str = Field(..., min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    priority: str = Field("MEDIUM", max_length=20)
    due_at: Optional[datetime] = None
    goal_id: Optional[str] = Field(None, max_length=36)

class TaskUpdate(BaseModel):
    title: Optional[str] = Field(None, min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    priority: Optional[str] = Field(None, max_length=20)
    due_at: Optional[datetime] = None
    goal_id: Optional[str] = Field(None, max_length=36)

class TaskResponse(BaseModel):
    id: str
    user_id: str
    title: str
    description: Optional[str]
    status: str
    priority: str
    due_at: Optional[datetime]
    goal_id: Optional[str]
    created_at: datetime
    updated_at: datetime
    completed_at: Optional[datetime]
    is_active: bool

    class Config:
        orm_mode = True
        from_attributes = True
