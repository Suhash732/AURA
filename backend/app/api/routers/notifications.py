from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.notification import NotificationCreate, NotificationResponse, NotificationListResponse, NotificationUpdate
from app.services.notification import NotificationService
from app.api.dependencies import get_current_user_id

router = APIRouter(prefix="/notifications", tags=["notifications"])

def get_notification_service(db: Session = Depends(get_db)):
    return NotificationService(db)

@router.post("", response_model=NotificationResponse)
def create_notification(req: NotificationCreate, svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    return svc.create_notification(user_id, req)

@router.get("", response_model=NotificationListResponse)
def list_notifications(svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    notifs = svc.list_notifications(user_id)
    return NotificationListResponse(notifications=notifs)

@router.get("/{id}", response_model=NotificationResponse)
def get_notification(id: str, svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    notif = svc.get_notification(user_id, id)
    if not notif:
        raise HTTPException(status_code=404, detail="Notification not found")
    return notif

@router.post("/{id}/read")
def mark_read(id: str, svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    if not svc.mark_read(user_id, id):
        raise HTTPException(status_code=404, detail="Notification not found")
    return {"status": "success"}

@router.post("/{id}/dismiss")
def dismiss_notification(id: str, svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    if not svc.dismiss_notification(user_id, id):
        raise HTTPException(status_code=404, detail="Notification not found")
    return {"status": "success"}

@router.post("/{id}/cancel")
def cancel_notification(id: str, svc: NotificationService = Depends(get_notification_service), user_id: str = Depends(get_current_user_id)):
    if not svc.cancel_notification(user_id, id):
        raise HTTPException(status_code=400, detail="Notification not found or cannot be cancelled")
    return {"status": "success"}
