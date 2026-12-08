import uuid
from datetime import datetime
from sqlalchemy import Column, String, Boolean, DateTime
from app.core.database import Base

class DeviceTokenModel(Base):
    __tablename__ = "device_tokens"

    id = Column(String(36), primary_key=True, index=True)
    user_id = Column(String, index=True, nullable=False)
    device_id = Column(String, index=True, nullable=False)
    fcm_token = Column(String, index=True, nullable=False)
    platform = Column(String, default="android")
    app_version = Column(String, nullable=True)
    enabled = Column(Boolean, default=True)
    created_at = Column(DateTime, default=datetime.utcnow)
    updated_at = Column(DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)
    last_seen_at = Column(DateTime, default=datetime.utcnow)

