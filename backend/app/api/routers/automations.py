from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.automation import AutomationCreate, AutomationUpdate, AutomationResponse, TriggerConfig
from app.services.automation import AutomationService
from app.automation.triggers import calculate_next_run
from typing import List

router = APIRouter(prefix="/automations", tags=["automations"])

def get_current_user_id() -> str:
    return "demo-user"

def get_automation_service(db: Session = Depends(get_db)) -> AutomationService:
    return AutomationService(db)

@router.post("", response_model=AutomationResponse)
def create_automation(req: AutomationCreate, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    try:
        return service.create_automation(user_id, req)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))

@router.get("", response_model=List[AutomationResponse])
def list_automations(service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    return service.list_automations(user_id)

@router.get("/{auto_id}", response_model=AutomationResponse)
def get_automation(auto_id: str, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.get_automation(user_id, auto_id)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found")
    return auto

@router.put("/{auto_id}", response_model=AutomationResponse)
def update_automation(auto_id: str, req: AutomationUpdate, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.update_automation(user_id, auto_id, req)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found")
    return auto

@router.post("/{auto_id}/enable", response_model=AutomationResponse)
def enable_automation(auto_id: str, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.enable_automation(user_id, auto_id)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found")
    return auto
    
@router.post("/{auto_id}/disable", response_model=AutomationResponse)
def disable_automation(auto_id: str, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.disable_automation(user_id, auto_id)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found")
    return auto

@router.post("/{auto_id}/run", response_model=AutomationResponse)
def run_automation(auto_id: str, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.execute_manual(user_id, auto_id)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found or not pending")
    return auto

@router.delete("/{auto_id}")
def delete_automation(auto_id: str, service: AutomationService = Depends(get_automation_service), user_id: str = Depends(get_current_user_id)):
    auto = service.delete_automation(user_id, auto_id)
    if not auto: raise HTTPException(status_code=404, detail="Automation not found")
    return {"status": "deleted"}

@router.post("/preview")
def preview_automation(req: AutomationCreate):
    from app.capabilities.registry import registry
    if not registry.exists(req.action_capability_id):
        raise HTTPException(status_code=400, detail="Unknown capability")
    next_run = calculate_next_run(req.trigger_type, req.trigger_config.dict(exclude_none=True))
    return {"status": "valid", "next_run_at": next_run}
