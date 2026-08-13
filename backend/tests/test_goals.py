import pytest
from app.core.database import SessionLocal
from app.services.goal import GoalService
from app.schemas.goal import GoalCreate, GoalUpdate, GoalProgressUpdate

@pytest.fixture
def db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

@pytest.fixture
def service(db):
    return GoalService(db)

def test_goal_create_and_progress(service):
    user_id = "test-user-g1"
    goal = service.create_goal(user_id, GoalCreate(title="Read books", target_value=10.0, unit="books"))
    assert goal.id is not None
    assert goal.status == "ACTIVE"
    
    # Progress update
    updated = service.update_progress(user_id, goal.id, GoalProgressUpdate(current_value=5.0))
    assert updated.current_value == 5.0
    assert updated.status == "ACTIVE"

def test_goal_automatic_completion(service):
    user_id = "test-user-g2"
    goal = service.create_goal(user_id, GoalCreate(title="Run 5k", target_value=5.0))
    
    updated = service.update_progress(user_id, goal.id, GoalProgressUpdate(current_value=6.0))
    assert updated.status == "COMPLETED"
    assert updated.completed_at is not None

def test_goal_pause_resume_cancel_delete(service):
    user_id = "test-user-g3"
    goal = service.create_goal(user_id, GoalCreate(title="Goal X"))
    
    paused = service.pause_goal(user_id, goal.id)
    assert paused.status == "PAUSED"
    
    resumed = service.resume_goal(user_id, goal.id)
    assert resumed.status == "ACTIVE"
    
    cancelled = service.cancel_goal(user_id, goal.id)
    assert cancelled.status == "CANCELLED"
    
    deleted = service.delete_goal(user_id, goal.id)
    assert deleted.is_active == False
    assert service.get_goal(user_id, goal.id) is None

def test_goal_invalid_target_and_progress():
    with pytest.raises(ValueError):
        GoalCreate(title="Bad Goal", target_value=-5.0)
    
    with pytest.raises(ValueError):
        GoalProgressUpdate(current_value=-1.0)
