from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict

class Role(str, Enum):
    SYSTEM = "system"
    USER = "user"
    ASSISTANT = "assistant"

class AIMessage(BaseModel):
    role: Role
    content: str
    
class AIRequest(BaseModel):
    messages: List[AIMessage]
    model: Optional[str] = None
    temperature: Optional[float] = None
    max_tokens: Optional[int] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class AIResponse(BaseModel):
    content: str
    provider: str
    model: str
    finish_reason: str = "stop"
    usage: Optional[Dict[str, int]] = Field(default_factory=dict)
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
