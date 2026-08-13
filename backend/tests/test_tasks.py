import pytest
from app.core.database import SessionLocal
from app.services.task import TaskService
from app.schemas.task import TaskCreate, TaskUpdate

@pytest.fixture
def db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

@pytest.fixture
def service(db):
    return TaskService(db)

def test_task_create_and_retrieve(service):
    user_id = "test-user-1"
    task = service.create_task(user_id, TaskCreate(title="Buy milk", priority="HIGH"))
    assert task.id is not None
    assert task.title == "Buy milk"
    
    fetched = service.get_task(user_id, task.id)
    assert fetched.id == task.id
    assert fetched.priority == "HIGH"
    
def test_task_isolation(service):
    t1 = service.create_task("user-A", TaskCreate(title="A task"))
    assert service.get_task("user-B", t1.id) is None

def test_task_update_and_complete(service):
    user_id = "test-user-2"
    task = service.create_task(user_id, TaskCreate(title="Task 1"))
    
    updated = service.update_task(user_id, task.id, TaskUpdate(title="Task 1 Updated"))
    assert updated.title == "Task 1 Updated"
    
    completed = service.complete_task(user_id, task.id)
    assert completed.status == "COMPLETED"
    assert completed.completed_at is not None

def test_task_cancel_and_delete(service):
    user_id = "test-user-3"
    task = service.create_task(user_id, TaskCreate(title="Task 2"))
    
    cancelled = service.cancel_task(user_id, task.id)
    assert cancelled.status == "CANCELLED"
    
    deleted = service.delete_task(user_id, task.id)
    assert deleted.is_active == False
    
    assert service.get_task(user_id, task.id) is None
    assert task not in service.list_tasks(user_id)
