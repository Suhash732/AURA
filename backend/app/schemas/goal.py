from pydantic import BaseModel, Field, validator
from typing import Optional
from datetime import datetime

class GoalCreate(BaseModel):
    title: str = Field(..., min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    target_value: Optional[float] = None
    unit: Optional[str] = Field(None, max_length=50)
    deadline: Optional[datetime] = None

    @validator('target_value')
    def check_target(cls, v):
        if v is not None and v <= 0:
            raise ValueError("target_value must be positive")
        return v

class GoalUpdate(BaseModel):
    title: Optional[str] = Field(None, min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    target_value: Optional[float] = None
    unit: Optional[str] = Field(None, max_length=50)
    deadline: Optional[datetime] = None

    @validator('target_value')
    def check_target(cls, v):
        if v is not None and v <= 0:
            raise ValueError("target_value must be positive")
        return v

class GoalProgressUpdate(BaseModel):
    current_value: float

    @validator('current_value')
    def check_value(cls, v):
        if v < 0:
            raise ValueError("current_value cannot be negative")
        return v

class GoalResponse(BaseModel):
    id: str
    user_id: str
    title: str
    description: Optional[str]
    status: str
    target_value: Optional[float]
    current_value: float
    unit: Optional[str]
    deadline: Optional[datetime]
    created_at: datetime
    updated_at: datetime
    completed_at: Optional[datetime]
    is_active: bool

    class Config:
        orm_mode = True
        from_attributes = True
