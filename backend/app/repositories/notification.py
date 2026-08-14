from sqlalchemy.orm import Session
from sqlalchemy import or_
from app.models.notification import NotificationModel, NotificationStatus
from datetime import datetime

class NotificationRepository:
    def __init__(self, db: Session):
        self.db = db

    def create(self, notification: NotificationModel) -> NotificationModel:
        self.db.add(notification)
        self.db.commit()
        self.db.refresh(notification)
        return notification

    def get_by_id(self, notification_id: str, user_id: str) -> NotificationModel:
        return self.db.query(NotificationModel).filter_by(id=notification_id, user_id=user_id).first()

    def get_by_dedupe(self, dedupe_key: str, user_id: str) -> NotificationModel:
        return self.db.query(NotificationModel).filter_by(dedupe_key=dedupe_key, user_id=user_id).first()

    def list_for_user(self, user_id: str) -> list[NotificationModel]:
        return self.db.query(NotificationModel).filter_by(user_id=user_id, is_active=True).order_by(NotificationModel.created_at.desc()).all()

    def get_pending(self) -> list[NotificationModel]:
        now = datetime.utcnow()
        return self.db.query(NotificationModel).filter(
            NotificationModel.is_active == True,
            NotificationModel.status.in_([NotificationStatus.PENDING, NotificationStatus.SCHEDULED]),
            or_(NotificationModel.scheduled_at == None, NotificationModel.scheduled_at <= now)
        ).all()

    def update(self, notification: NotificationModel):
        self.db.commit()
        self.db.refresh(notification)
        return notification

    def delete(self, notification: NotificationModel):
        self.db.delete(notification)
        self.db.commit()
