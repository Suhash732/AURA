import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

with open("tests/test_automation.py", "w") as f:
    f.write("""import pytest
from app.core.database import SessionLocal
from app.services.automation import AutomationService
from app.schemas.automation import AutomationCreate, TriggerConfig
from app.models.automation import AutomationModel
from datetime import datetime, timedelta, timezone

def utc_now():
    return datetime.now(timezone.utc)

@pytest.fixture
def db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

@pytest.fixture
def service(db):
    return AutomationService(db)

def test_automation_create_and_retrieve(service):
    req = AutomationCreate(
        name="Test Auto",
        trigger_type="TIME_DAILY",
        trigger_config=TriggerConfig(time="08:00"),
        action_capability_id="ANDROID_ALARM_CREATE",
        action_arguments={"hour": 8, "minute": 0}
    )
    auto = service.create_automation("test-user-1", req)
    assert auto.id is not None
    assert auto.name == "Test Auto"
    assert auto.next_run_at is not None
    
    fetched = service.get_automation("test-user-1", auto.id)
    assert fetched.id == auto.id
    
def test_automation_user_isolation(service):
    req = AutomationCreate(
        name="Iso Test",
        trigger_type="TIME_ONCE",
        trigger_config=TriggerConfig(run_at=utc_now() + timedelta(days=1)),
        action_capability_id="ANDROID_ALARM_CREATE",
        action_arguments={"hour": 1}
    )
    auto = service.create_automation("user-A", req)
    assert service.get_automation("user-B", auto.id) is None
    assert auto not in service.list_automations("user-B")

def test_automation_enable_disable(service):
    req = AutomationCreate(
        name="Toggle Test",
        trigger_type="TIME_DAILY",
        trigger_config=TriggerConfig(time="10:00"),
        action_capability_id="ANDROID_ALARM_CREATE",
        action_arguments={"hour": 1}
    )
    auto = service.create_automation("test-user-3", req)
    
    disabled = service.disable_automation("test-user-3", auto.id)
    assert disabled.enabled == False
    assert disabled.next_run_at is None
    
    enabled = service.enable_automation("test-user-3", auto.id)
    assert enabled.enabled == True
    assert enabled.next_run_at is not None

def test_invalid_capability_rejection(service):
    req = AutomationCreate(
        name="Bad Cap",
        trigger_type="TIME_DAILY",
        trigger_config=TriggerConfig(time="10:00"),
        action_capability_id="NON_EXISTENT_CAPABILITY",
        action_arguments={}
    )
    with pytest.raises(ValueError):
        service.create_automation("test-user-4", req)

def test_automation_scheduler_claim(service, db):
    req = AutomationCreate(
        name="Claim Test",
        trigger_type="TIME_ONCE",
        trigger_config=TriggerConfig(run_at=utc_now() - timedelta(minutes=5)),
        action_capability_id="ANDROID_ALARM_CREATE",
        action_arguments={"hour": 1, "minute": 1}
    )
    auto = service.create_automation("test-user-5", req)
    
    # Fake next_run_at to past
    auto.next_run_at = utc_now() - timedelta(minutes=5)
    service.repo.update(auto)
    
    due = service.repo.get_due_and_claim(utc_now())
    assert len(due) >= 1
    
    # Assert claimed
    fetched = service.repo.get_by_id(auto.id, "test-user-5")
    assert fetched.execution_state == "CLAIMED"
    
    # Subsequent calls shouldn't claim it again
    due_again = service.repo.get_due_and_claim(utc_now())
    assert auto.id not in [a.id for a in due_again]

def test_task_completion_event(service, db):
    req = AutomationCreate(
        name="Task Complete Test",
        trigger_type="TASK_COMPLETED",
        trigger_config=TriggerConfig(task_id="task-123"),
        action_capability_id="ANDROID_ALARM_CREATE",
        action_arguments={"hour": 5, "minute": 0}
    )
    auto = service.create_automation("test-user-6", req)
    
    service.evaluate_task_completion("task-123")
    
    # It should have executed and succeeded
    fetched = service.get_automation("test-user-6", auto.id)
    assert fetched.run_count == 1
    assert fetched.status == "COMPLETED" # since no next run

""")
print("Tests scaffolded.")
