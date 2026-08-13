import time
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
