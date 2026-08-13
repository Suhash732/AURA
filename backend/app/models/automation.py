from sqlalchemy import Column, String, DateTime, Boolean, Integer
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class AutomationModel(Base):
    __tablename__ = "automations"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    name = Column(String, nullable=False)
    description = Column(String, nullable=True)
    enabled = Column(Boolean, default=True, index=True)
    trigger_type = Column(String, nullable=False)
    trigger_config = Column(String, nullable=False) # JSON String
    action_capability_id = Column(String, nullable=False)
    action_arguments = Column(String, nullable=False) # JSON String
    status = Column(String, nullable=False, default="ACTIVE", index=True) # ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED
    next_run_at = Column(DateTime(timezone=True), nullable=True, index=True)
    last_run_at = Column(DateTime(timezone=True), nullable=True)
    last_result = Column(String, nullable=True) # JSON String
    run_count = Column(Integer, default=0)
    failure_count = Column(Integer, default=0)
    execution_state = Column(String, nullable=False, default="PENDING") # PENDING, CLAIMED, RUNNING
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now)
    is_active = Column(Boolean, default=True, index=True)
