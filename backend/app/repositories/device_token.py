from datetime import datetime
from sqlalchemy.orm import Session
from app.models.device import DeviceTokenModel

class DeviceTokenRepository:
    def __init__(self, db: Session):
        self.db = db

    def register_token(self, user_id: str, device_id: str, fcm_token: str, platform: str, app_version: str = "1.0") -> DeviceTokenModel:
        # Check if device_id exists for user
        token_record = self.db.query(DeviceTokenModel).filter_by(user_id=user_id, device_id=device_id).first()
        
        if token_record:
            token_record.fcm_token = fcm_token
            token_record.platform = platform
            token_record.app_version = app_version
            token_record.enabled = True
            token_record.last_seen_at = datetime.utcnow()
        else:
            import uuid
            token_record = DeviceTokenModel(
                id=f"dev-{uuid.uuid4().hex[:8]}",
                user_id=user_id,
                device_id=device_id,
                fcm_token=fcm_token,
                platform=platform,
                app_version=app_version,
                enabled=True,
                last_seen_at=datetime.utcnow()
            )
            self.db.add(token_record)
        
        # De-duplicate: If this exact fcm_token is used by another device (same or different user), deactivate it
        # FCM tokens map 1:1 to an app install on a device.
        duplicates = self.db.query(DeviceTokenModel).filter(
            DeviceTokenModel.fcm_token == fcm_token,
            DeviceTokenModel.id != token_record.id
        ).all()
        for d in duplicates:
            d.enabled = False
            
        self.db.commit()
        self.db.refresh(token_record)
        return token_record

    def get_active_tokens(self, user_id: str):
        return self.db.query(DeviceTokenModel).filter_by(user_id=user_id, enabled=True).all()

    def deactivate_token(self, fcm_token: str):
        tokens = self.db.query(DeviceTokenModel).filter_by(fcm_token=fcm_token).all()
        for t in tokens:
            t.enabled = False
        self.db.commit()

    def touch_token(self, user_id: str, device_id: str):
        token_record = self.db.query(DeviceTokenModel).filter_by(user_id=user_id, device_id=device_id).first()
        if token_record:
            token_record.last_seen_at = datetime.utcnow()
            self.db.commit()

    def delete_token(self, user_id: str, device_id: str):
        token_record = self.db.query(DeviceTokenModel).filter_by(user_id=user_id, device_id=device_id).first()
        if token_record:
            self.db.delete(token_record)
            self.db.commit()
