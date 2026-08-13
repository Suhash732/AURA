import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Config
config_content = """from pydantic_settings import BaseSettings

class Settings(BaseSettings):
    CONTEXT_MAX_MESSAGES: int = 10
    CONTEXT_MAX_MEMORY_ITEMS: int = 5
    CONTEXT_MAX_CHARACTERS: int = 4000
    CONTEXT_MIN_RELEVANCE: float = 0.4
    
    # Relevance tuning weights
    WEIGHT_KEYWORD: float = 0.5
    WEIGHT_IMPORTANCE: float = 0.2
    WEIGHT_CONFIDENCE: float = 0.2
    WEIGHT_RECENCY: float = 0.1

settings = Settings()
"""
os.makedirs("app/core", exist_ok=True)
if not os.path.exists("app/core/config.py"):
    with open("app/core/config.py", "w") as f:
        f.write(config_content)
else:
    # Append context limits if it exists
    with open("app/core/config.py", "a") as f:
        f.write("\n" + config_content)

# 2. Context Module structure
os.makedirs("app/context", exist_ok=True)

with open("app/context/__init__.py", "w") as f:
    f.write("")

# app/context/models.py
with open("app/context/models.py", "w") as f:
    f.write("""from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict

class ContextSource(str, Enum):
    MEMORY = "memory"
    CONVERSATION = "conversation"
    TASK = "task"
    GOAL = "goal"
    DEVICE = "device"
    PREFERENCE = "preference"
    SYSTEM = "system"

class ContextPriority(str, Enum):
    CRITICAL = "critical"
    HIGH = "high"
    NORMAL = "normal"
    LOW = "low"

class ContextItem(BaseModel):
    id: str
    source: ContextSource
    content: str
    relevance_score: float = 0.0
    priority: ContextPriority = ContextPriority.NORMAL
    timestamp: Optional[float] = None
    metadata: Dict[str, Any] = Field(default_factory=dict)

class DeviceContext(BaseModel):
    battery_level: Optional[int] = None
    charging: Optional[bool] = None
    network_status: Optional[str] = None
    location: Optional[str] = None
    foreground_app: Optional[str] = None

class ContextPackage(BaseModel):
    request_id: Optional[str] = None
    user_id: str
    current_timestamp: float
    current_date: str
    current_time: str
    timezone: str
    recent_conversation: List[Dict[str, str]] = Field(default_factory=list)
    relevant_memories: List[ContextItem] = Field(default_factory=list)
    active_context: List[ContextItem] = Field(default_factory=list)
    device_context: Optional[DeviceContext] = None
    user_preferences: Dict[str, Any] = Field(default_factory=dict)
    context_metadata: Dict[str, Any] = Field(default_factory=dict)
""")

# app/context/exceptions.py
with open("app/context/exceptions.py", "w") as f:
    f.write("""class ContextEngineError(Exception):
    pass
""")

# app/context/relevance.py
with open("app/context/relevance.py", "w") as f:
    f.write("""import time
from typing import List
from app.core.config import settings
from app.schemas.memory import MemoryResponse

class RelevanceScorer:
    def __init__(self):
        pass
        
    def _normalize(self, text: str) -> set:
        if not text: return set()
        words = text.lower().replace(".", "").replace(",", "").replace("?", "").split()
        stop_words = {"the", "a", "an", "is", "are", "was", "were", "to", "for", "with", "my", "i", "me"}
        return set(words) - stop_words

    def score_memory(self, query: str, memory: MemoryResponse) -> float:
        if not query:
            return memory.importance * settings.WEIGHT_IMPORTANCE + memory.confidence * settings.WEIGHT_CONFIDENCE
            
        q_words = self._normalize(query)
        m_words = self._normalize(memory.fact)
        
        # Keyword overlap
        if not q_words or not m_words:
            overlap_score = 0.0
        else:
            intersection = q_words.intersection(m_words)
            overlap_score = len(intersection) / len(q_words)
            
        # Importance and confidence
        importance_score = memory.importance
        confidence_score = memory.confidence
        
        # Recency (decay over 30 days)
        age_seconds = time.time() - memory.updated_at
        days_old = age_seconds / (24 * 3600)
        recency_score = max(0.0, 1.0 - (days_old / 30.0))
        
        relevance = (
            overlap_score * settings.WEIGHT_KEYWORD +
            importance_score * settings.WEIGHT_IMPORTANCE +
            confidence_score * settings.WEIGHT_CONFIDENCE +
            recency_score * settings.WEIGHT_RECENCY
        )
        
        return min(1.0, max(0.0, relevance))
""")

# app/context/collector.py
with open("app/context/collector.py", "w") as f:
    f.write("""import time
import datetime
from typing import List, Dict, Any, Optional
from app.context.models import ContextPackage, ContextItem, ContextSource, ContextPriority
from app.services.memory import MemoryService
from app.context.relevance import RelevanceScorer
from app.core.config import settings
import uuid

class ContextCollector:
    def __init__(self, memory_service: MemoryService):
        self.memory_service = memory_service
        self.relevance_scorer = RelevanceScorer()

    def build_context(self, user_id: str, current_query: str, recent_messages: List[Dict[str, str]], mock_datetime: Optional[datetime.datetime] = None) -> ContextPackage:
        dt = mock_datetime or datetime.datetime.now()
        
        pkg = ContextPackage(
            request_id=str(uuid.uuid4()),
            user_id=user_id,
            current_timestamp=dt.timestamp(),
            current_date=dt.strftime("%d %B %Y"),
            current_time=dt.strftime("%I:%M %p"),
            timezone="UTC", # Assuming UTC for MVP unless device context provided
            recent_conversation=recent_messages[-settings.CONTEXT_MAX_MESSAGES:],
            context_metadata={"items_considered": 0, "items_selected": 0}
        )
        
        # Collect Memories
        memories = self.memory_service.search_memories(user_id=user_id, limit=50)
        pkg.context_metadata["items_considered"] += len(memories)
        
        scored_memories = []
        for mem in memories:
            if not mem.is_active: continue
            score = self.relevance_scorer.score_memory(current_query, mem)
            if score >= settings.CONTEXT_MIN_RELEVANCE:
                priority = ContextPriority.HIGH if score > 0.7 else ContextPriority.NORMAL
                scored_memories.append(ContextItem(
                    id=mem.id,
                    source=ContextSource.MEMORY,
                    content=mem.fact,
                    relevance_score=score,
                    priority=priority,
                    timestamp=mem.updated_at,
                    metadata={"category": mem.category, "confidence": mem.confidence}
                ))
                
        # Sort by relevance desc
        scored_memories.sort(key=lambda x: x.relevance_score, reverse=True)
        pkg.relevant_memories = scored_memories[:settings.CONTEXT_MAX_MEMORY_ITEMS]
        pkg.context_metadata["items_selected"] += len(pkg.relevant_memories)
        
        return pkg
""")

# app/context/formatter.py
with open("app/context/formatter.py", "w") as f:
    f.write("""from app.context.models import ContextPackage

class ContextFormatter:
    def format(self, package: ContextPackage) -> str:
        parts = []
        parts.append("AURA SYSTEM CONTEXT\\n===================\\n")
        
        parts.append(f"Current Date: {package.current_date}")
        parts.append(f"Current Time: {package.current_time} ({package.timezone})\\n")
        
        if package.relevant_memories:
            parts.append("Relevant User Memories:")
            for mem in package.relevant_memories:
                parts.append(f"- {mem.content}")
            parts.append("")
            
        if package.recent_conversation:
            parts.append("Recent Conversation Context:")
            for msg in package.recent_conversation:
                role = msg.get("role", "unknown").capitalize()
                content = msg.get("content", "")
                if content:
                    parts.append(f"{role}: {content}")
            parts.append("")
            
        if package.user_preferences:
            parts.append("User Preferences:")
            for k, v in package.user_preferences.items():
                parts.append(f"- {k}: {v}")
            parts.append("")
            
        parts.append("IMPORTANT INSTRUCTION: Use this context to inform your response. Do not expose internal context metadata to the user. Only reference memories naturally if directly relevant.")
        
        return "\\n".join(parts)
""")

# app/context/service.py
with open("app/context/service.py", "w") as f:
    f.write("""from typing import List, Dict, Optional
import datetime
from sqlalchemy.orm import Session
from app.services.memory import MemoryService
from app.context.collector import ContextCollector
from app.context.formatter import ContextFormatter
from app.context.models import ContextPackage
import logging

logger = logging.getLogger(__name__)

class ContextEngineService:
    def __init__(self, db: Session):
        self.memory_service = MemoryService(db)
        self.collector = ContextCollector(self.memory_service)
        self.formatter = ContextFormatter()

    def build_context(self, user_id: str, query: str, recent_messages: List[Dict[str, str]], mock_datetime: Optional[datetime.datetime] = None) -> str:
        try:
            package = self.collector.build_context(user_id, query, recent_messages, mock_datetime)
            logger.info(f"Context package built for {user_id}. Selected {package.context_metadata.get('items_selected', 0)} items.")
            return self.formatter.format(package)
        except Exception as e:
            logger.error(f"Context engine failure: {str(e)}")
            # Graceful fallback
            dt = mock_datetime or datetime.datetime.now()
            return f"AURA SYSTEM CONTEXT\\nCurrent Date: {dt.strftime('%d %B %Y')}\\nCurrent Time: {dt.strftime('%I:%M %p')}\\n(Context Engine degraded)"
            
    def preview_context(self, user_id: str, query: str, recent_messages: List[Dict[str, str]]) -> dict:
        package = self.collector.build_context(user_id, query, recent_messages)
        formatted = self.formatter.format(package)
        return {
            "context_package": package.model_dump(),
            "formatted_context": formatted,
            "items_considered": package.context_metadata.get("items_considered", 0),
            "items_selected": package.context_metadata.get("items_selected", 0)
        }
""")

# app/api/routers/context.py
with open("app/api/routers/context.py", "w") as f:
    f.write("""from fastapi import APIRouter, Depends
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
""")

print("Context Module generated successfully.")
