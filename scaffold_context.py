import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Update models.py
with open("app/context/models.py", "r") as f:
    content = f.read()
if "active_tasks" not in content:
    content = content.replace(
        "relevant_memories: List[ContextItem] = Field(default_factory=list)",
        "relevant_memories: List[ContextItem] = Field(default_factory=list)\n    active_tasks: List[ContextItem] = Field(default_factory=list)\n    active_goals: List[ContextItem] = Field(default_factory=list)"
    )
    # Add TASK and GOAL to ContextSource enum
    content = content.replace(
        "MEMORY = \"MEMORY\"",
        "MEMORY = \"MEMORY\"\n    TASK = \"TASK\"\n    GOAL = \"GOAL\""
    )
    with open("app/context/models.py", "w") as f:
        f.write(content)

# 2. Update config.py
with open("app/core/config.py", "r") as f:
    content = f.read()
if "CONTEXT_MAX_TASK_ITEMS" not in content:
    content = content.replace(
        "CONTEXT_MAX_MEMORY_ITEMS: int = 5",
        "CONTEXT_MAX_MEMORY_ITEMS: int = 5\n    CONTEXT_MAX_TASK_ITEMS: int = 5\n    CONTEXT_MAX_GOAL_ITEMS: int = 5"
    )
    with open("app/core/config.py", "w") as f:
        f.write(content)

# 3. Update collector.py
collector_code = """import time
import datetime
from typing import List, Dict, Any, Optional
from app.context.models import ContextPackage, ContextItem, ContextSource, ContextPriority
from app.services.memory import MemoryService
from app.services.task import TaskService
from app.services.goal import GoalService
from app.context.relevance import RelevanceScorer
from app.core.config import settings
from sqlalchemy.orm import Session
from app.core.database import SessionLocal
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
            timezone="UTC",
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
            
        return pkg
"""
with open("app/context/collector.py", "w") as f:
    f.write(collector_code)

# 4. Update formatter.py
with open("app/context/formatter.py", "r") as f:
    content = f.read()

tasks_goals_format = """
        if package.active_goals:
            lines.append("Active Goals:")
            for g in package.active_goals:
                lines.append(f"- {g.content}")
            lines.append("")

        if package.active_tasks:
            lines.append("Important Pending Tasks:")
            for t in package.active_tasks:
                lines.append(f"- {t.content}")
            lines.append("")
"""
if "Active Goals" not in content:
    content = content.replace(
        "if package.relevant_memories:",
        tasks_goals_format + "        if package.relevant_memories:"
    )
    with open("app/context/formatter.py", "w") as f:
        f.write(content)

print("Context Engine updated.")
