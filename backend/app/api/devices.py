from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.repositories.device_token import DeviceTokenRepository
MOCK_USER_ID = "default_user"

def get_current_user():
    return MOCK_USER_ID

router = APIRouter()

class DeviceRegistrationRequest(BaseModel):
    device_id: str
    fcm_token: str
    platform: str = "android"
    app_version: str = "1.0"

class DeviceRegistrationResponse(BaseModel):
    device_id: str
    registered: bool

@router.post("/register", response_model=DeviceRegistrationResponse)
def register_device(
    req: DeviceRegistrationRequest,
    db: Session = Depends(get_db),
    user_id: str = MOCK_USER_ID
):
    repo = DeviceTokenRepository(db)
    token = repo.register_token(
        user_id=user_id,
        device_id=req.device_id,
        fcm_token=req.fcm_token,
        platform=req.platform,
        app_version=req.app_version
    )
    return DeviceRegistrationResponse(device_id=token.device_id, registered=True)

@router.delete("/{device_id}")
def unregister_device(
    device_id: str,
    db: Session = Depends(get_db),
    user_id: str = Depends(get_current_user)
):
    repo = DeviceTokenRepository(db)
    repo.delete_token(user_id=user_id, device_id=device_id)
    return {"status": "success"}

@router.post("/{device_id}/heartbeat")
def device_heartbeat(
    device_id: str,
    db: Session = Depends(get_db),
    user_id: str = Depends(get_current_user)
):
    repo = DeviceTokenRepository(db)
    repo.touch_token(user_id=user_id, device_id=device_id)
    return {"status": "success"}
