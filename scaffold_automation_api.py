import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Update Capability Registry
registry_path = "app/capabilities/registry.py"
with open(registry_path, "r") as f:
    registry_code = f.read()

new_caps = """
from app.services.automation import AutomationService
from app.schemas.automation import AutomationCreate, AutomationUpdate
from app.automation.triggers import calculate_next_run
import json

# --- AUTOMATIONS ---
def exec_auto_create(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        data = AutomationCreate(**args)
        auto = svc.create_automation(MOCK_USER_ID, data)
        return {"automation_id": auto.id, "status": "success"}

registry.register(Capability(
    id="AUTOMATION_CREATE", name="Create Automation", description="Create a new automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"name": {"type": "string"}, "trigger_type": {"type": "string"}, "trigger_config": {"type": "object"}, "action_capability_id": {"type": "string"}, "action_arguments": {"type": "object"}}, "required": ["name", "trigger_type", "action_capability_id"]},
    output_schema={"type": "object"}
), exec_auto_create, verify_op)

def exec_auto_read(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        auto = svc.get_automation(MOCK_USER_ID, args["id"])
        return {"automation": {"id": auto.id, "name": auto.name, "status": auto.status} if auto else None}

registry.register(Capability(
    id="AUTOMATION_READ", name="Read Automation", description="Read an automation.",
    permission="READ_AUTOMATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_read, verify_op)

def exec_auto_search(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        autos = svc.list_automations(MOCK_USER_ID)
        return {"automations": [{"id": a.id, "name": a.name, "status": a.status} for a in autos]}

registry.register(Capability(
    id="AUTOMATION_SEARCH", name="Search Automations", description="Search automations.",
    permission="READ_AUTOMATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_auto_search, verify_op)

def exec_auto_update(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        data = AutomationUpdate(**args)
        auto = svc.update_automation(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_UPDATE", name="Update Automation", description="Update an automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_update, verify_op)

def exec_auto_enable(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        auto = svc.enable_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_ENABLE", name="Enable Automation", description="Enable automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_enable, verify_op)

def exec_auto_disable(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        auto = svc.disable_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_DISABLE", name="Disable Automation", description="Disable automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_disable, verify_op)

def exec_auto_delete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        auto = svc.delete_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_DELETE", name="Delete Automation", description="Delete an automation.",
    permission="DELETE_AUTOMATION", risk_level=RiskLevel.HIGH, requires_confirmation=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_delete, verify_op)

def exec_auto_run(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = AutomationService(db)
        auto = svc.execute_manual(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_RUN", name="Run Automation", description="Run an automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_run, verify_op)

"""
if "exec_auto_create" not in registry_code:
    registry_code += new_caps
    with open(registry_path, "w") as f:
        f.write(registry_code)

# 2. REST Router
os.makedirs("app/api/routers", exist_ok=True)
with open("app/api/routers/automations.py", "w") as f:
    f.write("""from fastapi import APIRouter, Depends, HTTPException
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
""")

# 3. Main.py Integration
with open("app/main.py", "r") as f:
    main_code = f.read()

if "automations" not in main_code:
    main_code = main_code.replace(
        "from app.api.routers import context, tasks, goals",
        "from app.api.routers import context, tasks, goals, automations"
    )
    main_code = main_code.replace(
        "app.include_router(goals.router)",
        "app.include_router(goals.router)\napp.include_router(automations.router)"
    )
    main_code = main_code.replace(
        "from fastapi import FastAPI",
        "from fastapi import FastAPI\nfrom app.automation.scheduler import scheduler"
    )
    # Add Lifespan
    if "@app.on_event" not in main_code:
        main_code = main_code.replace(
            "app = FastAPI(title=\"AURA AI Backend\", version=\"1.0.0\")",
            "app = FastAPI(title=\"AURA AI Backend\", version=\"1.0.0\")\n\n@app.on_event(\"startup\")\ndef startup_event():\n    scheduler.start()\n\n@app.on_event(\"shutdown\")\ndef shutdown_event():\n    scheduler.stop()\n"
        )
    with open("app/main.py", "w") as f:
        f.write(main_code)

# 4. Context Collector Integration
collector_path = "app/context/collector.py"
with open(collector_path, "r") as f:
    collector_code = f.read()

if "active_automations" not in collector_code:
    # Update ContextPackage in models.py first
    with open("app/context/models.py", "r") as f:
        models_code = f.read()
    if "active_automations" not in models_code:
        models_code = models_code.replace(
            "active_goals: List[ContextItem] = Field(default_factory=list)",
            "active_goals: List[ContextItem] = Field(default_factory=list)\n    active_automations: List[ContextItem] = Field(default_factory=list)"
        )
        models_code = models_code.replace("GOAL = \"GOAL\"", "GOAL = \"GOAL\"\n    AUTOMATION = \"AUTOMATION\"")
        with open("app/context/models.py", "w") as f:
            f.write(models_code)
            
    # Update collector.py
    collector_code = collector_code.replace(
        "from app.services.goal import GoalService",
        "from app.services.goal import GoalService\nfrom app.services.automation import AutomationService"
    )
    collector_code = collector_code.replace(
        "pkg.context_metadata[\"items_selected\"] += len(pkg.active_goals)",
        "pkg.context_metadata[\"items_selected\"] += len(pkg.active_goals)\n            \n            auto_svc = AutomationService(db)\n            autos = [a for a in auto_svc.list_automations(user_id) if a.enabled]\n            pkg.context_metadata[\"items_considered\"] += len(autos)\n            pkg.active_automations = [ContextItem(\n                id=a.id, source=ContextSource.AUTOMATION, content=f\"{a.name} - {a.trigger_type}\",\n                relevance_score=1.0, priority=ContextPriority.NORMAL, timestamp=a.updated_at,\n                metadata={\"status\": a.status, \"next_run\": a.next_run_at}\n            ) for a in autos[:5]]\n            pkg.context_metadata[\"items_selected\"] += len(pkg.active_automations)"
    )
    with open(collector_path, "w") as f:
        f.write(collector_code)
        
    # Update formatter.py
    with open("app/context/formatter.py", "r") as f:
        formatter_code = f.read()
    formatter_code = formatter_code.replace(
        "if package.active_tasks:",
        "if package.active_automations:\n            lines.append(\"Active Automations:\")\n            for a in package.active_automations:\n                lines.append(f\"- {a.content}\")\n            lines.append(\"\")\n\n        if package.active_tasks:"
    )
    with open("app/context/formatter.py", "w") as f:
        f.write(formatter_code)

print("API, Registry, and Context Engine integrations complete.")
