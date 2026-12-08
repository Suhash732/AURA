import time
import datetime
from typing import List, Dict, Any, Optional
from app.context.models import ContextPackage, ContextItem, ContextSource, ContextPriority
from app.services.memory import MemoryService
from app.services.task import TaskService
from app.services.goal import GoalService
from app.services.automation import AutomationService
from app.services.notification import NotificationService
from app.context.relevance import RelevanceScorer
from app.core.config import settings
from sqlalchemy.orm import Session
from app.core.database import SessionLocal
import uuid

class ContextCollector:
    def __init__(self, memory_service: MemoryService):
        self.memory_service = memory_service
        self.relevance_scorer = RelevanceScorer()

    def build_context(self, user_id: str, current_query: str, recent_messages: List[Dict[str, str]], mock_datetime: Optional[datetime.datetime] = None, device_context_raw: Optional[Dict] = None) -> ContextPackage:
        dt = mock_datetime or datetime.datetime.now()
        
        pkg = ContextPackage(
            request_id=str(uuid.uuid4()),
            user_id=user_id,
            current_timestamp=dt.timestamp(),
            current_date=dt.strftime("%d %B %Y"),
            current_time=dt.strftime("%I:%M %p"),
            timezone="UTC",
            recent_conversation=recent_messages[-settings.CONTEXT_MAX_MESSAGES:],
            context_metadata={"items_considered": 0, "items_selected": 0}
        )
        
        if device_context_raw:
            from app.context.models import DeviceContextSnapshot
            pkg.device_context = DeviceContextSnapshot(**device_context_raw)

        
        if device_context_raw:
            from app.context.models import DeviceContextSnapshot
            pkg.device_context = DeviceContextSnapshot(**device_context_raw)

        
        if device_context_raw:
            from app.context.models import DeviceContextSnapshot
            pkg.device_context = DeviceContextSnapshot(**device_context_raw)

        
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
                    id=mem.id, source=ContextSource.MEMORY, content=mem.fact,
                    relevance_score=score, priority=priority, timestamp=mem.updated_at,
                    metadata={"category": mem.category, "confidence": mem.confidence}
                ))
        scored_memories.sort(key=lambda x: x.relevance_score, reverse=True)
        pkg.relevant_memories = scored_memories[:settings.CONTEXT_MAX_MEMORY_ITEMS]
        pkg.context_metadata["items_selected"] += len(pkg.relevant_memories)

        # Collect Tasks and Goals
        with SessionLocal() as db:
            task_svc = TaskService(db)
            goal_svc = GoalService(db)
            
            tasks = [t for t in task_svc.list_tasks(user_id) if t.status in ["PENDING", "IN_PROGRESS"]]
            pkg.context_metadata["items_considered"] += len(tasks)
            pkg.active_tasks = [ContextItem(
                id=t.id, source=ContextSource.TASK, content=f"{t.title} - {t.priority}",
                relevance_score=1.0, priority=ContextPriority.NORMAL, timestamp=t.updated_at,
                metadata={"status": t.status, "priority": t.priority}
            ) for t in tasks[:settings.CONTEXT_MAX_TASK_ITEMS]]
            pkg.context_metadata["items_selected"] += len(pkg.active_tasks)

            goals = [g for g in goal_svc.list_goals(user_id) if g.status in ["ACTIVE"]]
            pkg.context_metadata["items_considered"] += len(goals)
            pkg.active_goals = [ContextItem(
                id=g.id, source=ContextSource.GOAL, content=f"{g.title} - {g.current_value}/{g.target_value} {g.unit or ''}",
                relevance_score=1.0, priority=ContextPriority.NORMAL, timestamp=g.updated_at,
                metadata={"status": g.status, "progress": g.current_value, "target": g.target_value}
            ) for g in goals[:settings.CONTEXT_MAX_GOAL_ITEMS]]
            pkg.context_metadata["items_selected"] += len(pkg.active_goals)
            
            auto_svc = AutomationService(db)
            autos = [a for a in auto_svc.list_automations(user_id) if a.enabled]
            pkg.context_metadata["items_considered"] += len(autos)
            pkg.active_automations = [ContextItem(
                id=a.id, source=ContextSource.AUTOMATION, content=f"{a.name} - {a.trigger_type}",
                relevance_score=1.0, priority=ContextPriority.NORMAL, timestamp=a.updated_at,
                metadata={"status": a.status, "next_run": a.next_run_at}
            ) for a in autos[:5]]
            pkg.context_metadata["items_selected"] += len(pkg.active_automations)
            
        return pkg
