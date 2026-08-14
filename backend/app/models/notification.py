from sqlalchemy import Column, String, Integer, DateTime, Boolean, Enum
import enum
from datetime import datetime
import json
from app.core.database import Base

class NotificationType(enum.Enum):
    TASK_REMINDER = "TASK_REMINDER"
    GOAL_UPDATE = "GOAL_UPDATE"
    GOAL_COMPLETED = "GOAL_COMPLETED"
    AUTOMATION_RESULT = "AUTOMATION_RESULT"
    SYSTEM = "SYSTEM"
    AI_MESSAGE = "AI_MESSAGE"
    CONFIRMATION_REQUIRED = "CONFIRMATION_REQUIRED"
    ERROR = "ERROR"

class NotificationPriority(enum.Enum):
    LOW = "LOW"
    DEFAULT = "DEFAULT"
    HIGH = "HIGH"
    URGENT = "URGENT"

class NotificationStatus(enum.Enum):
    PENDING = "PENDING"
    SCHEDULED = "SCHEDULED"
    SENDING = "SENDING"
    SENT = "SENT"
    DELIVERED = "DELIVERED"
    READ = "READ"
    DISMISSED = "DISMISSED"
    FAILED = "FAILED"
    CANCELLED = "CANCELLED"

class NotificationModel(Base):
    __tablename__ = "notifications"

    id = Column(String, primary_key=True, index=True)
    user_id = Column(String, index=True)
    title = Column(String)
    body = Column(String)
    notification_type = Column(Enum(NotificationType))
    priority = Column(Enum(NotificationPriority))
    status = Column(Enum(NotificationStatus))
    channel = Column(String)
    source_type = Column(String, nullable=True)
    source_id = Column(String, nullable=True)
    dedupe_key = Column(String, unique=True, index=True, nullable=True)
    
    scheduled_at = Column(DateTime, nullable=True)
    sent_at = Column(DateTime, nullable=True)
    delivered_at = Column(DateTime, nullable=True)
    read_at = Column(DateTime, nullable=True)
    dismissed_at = Column(DateTime, nullable=True)
    
    failure_count = Column(Integer, default=0)
    last_error = Column(String, nullable=True)
    last_attempt_at = Column(DateTime, nullable=True)
    
    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)
    is_active = Column(Boolean, default=True)
    metadata_json = Column("metadata", String, nullable=True)

    @property
    def meta_dict(self):
        return json.loads(self.metadata_json) if self.metadata_json else {}

    @meta_dict.setter
    def meta_dict(self, value):
        self.metadata_json = json.dumps(value) if value else None
