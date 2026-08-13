from sqlalchemy import Column, String, Float, Boolean, DateTime, Index
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class MemoryModel(Base):
    __tablename__ = "memories"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    fact = Column(String, nullable=False)
    category = Column(String, nullable=False, index=True)
    confidence = Column(Float, nullable=False, default=1.0)
    source = Column(String, nullable=False)
    importance = Column(Float, nullable=False, default=0.5)
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now, index=True)
    last_accessed_at = Column(DateTime(timezone=True), default=utc_now)
    is_active = Column(Boolean, default=True, index=True)
    metadata_json = Column(String, nullable=True) # JSON serialized string for simplicity
