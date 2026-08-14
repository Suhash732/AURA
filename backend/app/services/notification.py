import uuid
from datetime import datetime
from sqlalchemy.orm import Session
from app.models.notification import NotificationModel, NotificationStatus
from app.schemas.notification import NotificationCreate, NotificationUpdate
from app.repositories.notification import NotificationRepository
from app.notifications.delivery import delivery_provider

def utc_now():
    return datetime.utcnow()

class NotificationService:
    def __init__(self, db: Session):
        self.repo = NotificationRepository(db)

    def create_notification(self, user_id: str, req: NotificationCreate) -> NotificationModel:
        if req.dedupe_key:
            existing = self.repo.get_by_dedupe(req.dedupe_key, user_id)
            if existing:
                return existing # Idempotent

        model = NotificationModel(
            id=f"notif-{uuid.uuid4().hex[:8]}",
            user_id=user_id,
            title=req.title,
            body=req.body,
            notification_type=req.notification_type,
            priority=req.priority,
            channel=req.channel,
            source_type=req.source_type,
            source_id=req.source_id,
            dedupe_key=req.dedupe_key,
            scheduled_at=req.scheduled_at,
            status=NotificationStatus.SCHEDULED if req.scheduled_at else NotificationStatus.PENDING
        )
        model.meta_dict = req.meta_dict
        return self.repo.create(model)

    def get_notification(self, user_id: str, notif_id: str):
        return self.repo.get_by_id(notif_id, user_id)

    def list_notifications(self, user_id: str):
        return self.repo.list_for_user(user_id)

    def send_notification(self, user_id: str, notif_id: str) -> bool:
        notif = self.repo.get_by_id(notif_id, user_id)
        if not notif: return False
        
        if notif.status not in (NotificationStatus.PENDING, NotificationStatus.SCHEDULED, NotificationStatus.FAILED):
            return False

        notif.status = NotificationStatus.SENDING
        notif.last_attempt_at = utc_now()
        self.repo.update(notif)
        
        payload = {
            "id": notif.id,
            "title": notif.title,
            "body": notif.body,
            "type": notif.notification_type.value,
            "priority": notif.priority.value,
            "channel": notif.channel,
            "metadata": notif.meta_dict
        }

        success = False
        try:
            success = delivery_provider.send(user_id, payload)
        except Exception as e:
            notif.last_error = str(e)
            success = False

        if success:
            notif.status = NotificationStatus.SENT
            notif.sent_at = utc_now()
        else:
            notif.status = NotificationStatus.FAILED
            notif.failure_count += 1
            
        self.repo.update(notif)
        return success

    def mark_read(self, user_id: str, notif_id: str) -> bool:
        notif = self.repo.get_by_id(notif_id, user_id)
        if not notif: return False
        if notif.status in (NotificationStatus.READ, NotificationStatus.DISMISSED, NotificationStatus.CANCELLED):
            return True
            
        notif.status = NotificationStatus.READ
        notif.read_at = utc_now()
        self.repo.update(notif)
        return True

    def dismiss_notification(self, user_id: str, notif_id: str) -> bool:
        notif = self.repo.get_by_id(notif_id, user_id)
        if not notif: return False
        if notif.status in (NotificationStatus.DISMISSED, NotificationStatus.CANCELLED):
            return True
            
        notif.status = NotificationStatus.DISMISSED
        notif.dismissed_at = utc_now()
        self.repo.update(notif)
        return True

    def cancel_notification(self, user_id: str, notif_id: str) -> bool:
        notif = self.repo.get_by_id(notif_id, user_id)
        if not notif: return False
        
        if notif.status in (NotificationStatus.PENDING, NotificationStatus.SCHEDULED):
            notif.status = NotificationStatus.CANCELLED
            notif.is_active = False
            self.repo.update(notif)
            return True
        return False
        
    def process_pending_notifications(self):
        pending = self.repo.get_pending()
        for p in pending:
            self.send_notification(p.user_id, p.id)
