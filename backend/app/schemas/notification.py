from pydantic import BaseModel, Field, constr
from typing import Optional, Dict, Any
from datetime import datetime
from app.models.notification import NotificationType, NotificationPriority, NotificationStatus

class NotificationCreate(BaseModel):
    title: constr(min_length=1, max_length=100)
    body: constr(min_length=1, max_length=500)
    notification_type: NotificationType
    priority: NotificationPriority = NotificationPriority.DEFAULT
    channel: Optional[str] = "AURA_GENERAL"
    source_type: Optional[str] = None
    source_id: Optional[str] = None
    dedupe_key: Optional[str] = None
    scheduled_at: Optional[datetime] = None
    meta_dict: Optional[Dict[str, Any]] = Field(default_factory=dict, alias="metadata")

class NotificationUpdate(BaseModel):
    status: Optional[NotificationStatus] = None
    last_error: Optional[str] = None

class NotificationResponse(BaseModel):
    id: str
    user_id: str
    title: str
    body: str
    notification_type: NotificationType
    priority: NotificationPriority
    status: NotificationStatus
    channel: str
    source_type: Optional[str]
    source_id: Optional[str]
    dedupe_key: Optional[str]
    scheduled_at: Optional[datetime]
    sent_at: Optional[datetime]
    delivered_at: Optional[datetime]
    read_at: Optional[datetime]
    dismissed_at: Optional[datetime]
    failure_count: int
    last_error: Optional[str]
    last_attempt_at: Optional[datetime]
    created_at: datetime
    updated_at: datetime
    is_active: bool
    meta_dict: Optional[Dict[str, Any]] = Field(None, serialization_alias="metadata")

    class Config:
        from_attributes = True

class NotificationListResponse(BaseModel):
    notifications: list[NotificationResponse]
