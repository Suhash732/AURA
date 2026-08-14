from typing import List, Dict, Optional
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

    def build_context(self, user_id: str, query: str, recent_messages: List[Dict[str, str]], mock_datetime: Optional[datetime.datetime] = None, device_context_raw: Optional[Dict] = None) -> str:
        try:
            package = self.collector.build_context(user_id, query, recent_messages, mock_datetime, device_context_raw)
            logger.info(f"Context package built for {user_id}. Selected {package.context_metadata.get('items_selected', 0)} items.")
            return self.formatter.format(package)
        except Exception as e:
            logger.error(f"Context engine failure: {str(e)}")
            # Graceful fallback
            dt = mock_datetime or datetime.datetime.now()
            return f"AURA SYSTEM CONTEXT\nCurrent Date: {dt.strftime('%d %B %Y')}\nCurrent Time: {dt.strftime('%I:%M %p')}\n(Context Engine degraded)"
            
    def preview_context(self, user_id: str, query: str, recent_messages: List[Dict[str, str]]) -> dict:
        package = self.collector.build_context(user_id, query, recent_messages)
        formatted = self.formatter.format(package)
        return {
            "context_package": package.model_dump(),
            "formatted_context": formatted,
            "items_considered": package.context_metadata.get("items_considered", 0),
            "items_selected": package.context_metadata.get("items_selected", 0)
        }
