import pytest
from app.models.notification import NotificationModel, NotificationType, NotificationPriority, NotificationStatus
from app.schemas.notification import NotificationCreate, NotificationUpdate
from app.services.notification import NotificationService
from app.repositories.notification import NotificationRepository
from app.core.database import SessionLocal, Base, engine
from app.capabilities.registry import registry
import json
from datetime import datetime, timedelta

@pytest.fixture(scope="module", autouse=True)
def setup_db():
    Base.metadata.create_all(bind=engine)
    yield
    # No teardown to keep db intact for other tests if they run concurrently, but usually tests isolate

@pytest.fixture
def db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

@pytest.fixture
def service(db):
    return NotificationService(db)

def test_notification_create(service, db):
    req = NotificationCreate(
        title="Test Notif",
        body="This is a test notification",
        notification_type=NotificationType.SYSTEM,
        priority=NotificationPriority.DEFAULT
    )
    notif = service.create_notification("user1", req)
    assert notif.id.startswith("notif-")
    assert notif.user_id == "user1"
    assert notif.title == "Test Notif"
    assert notif.body == "This is a test notification"
    assert notif.notification_type == NotificationType.SYSTEM
    assert notif.priority == NotificationPriority.DEFAULT
    assert notif.status == NotificationStatus.PENDING
    assert notif.is_active == True

def test_notification_user_isolation(service, db):
    req = NotificationCreate(
        title="User 1 Notif",
        body="Body",
        notification_type=NotificationType.SYSTEM
    )
    notif1 = service.create_notification("user1", req)
    
    # User 2 cannot read
    assert service.get_notification("user2", notif1.id) is None
    
    # User 2 cannot mark read
    assert service.mark_read("user2", notif1.id) == False
    
    # User 2 cannot dismiss
    assert service.dismiss_notification("user2", notif1.id) == False
    
    # User 2 cannot cancel
    assert service.cancel_notification("user2", notif1.id) == False

def test_notification_idempotency_dedupe_key(service, db):
    req1 = NotificationCreate(
        title="Dedupe Test",
        body="Body",
        notification_type=NotificationType.SYSTEM,
        dedupe_key="auto:123:ts1"
    )
    notif1 = service.create_notification("user_dedupe", req1)
    
    req2 = NotificationCreate(
        title="Dedupe Test Duplicate",
        body="Should not create new",
        notification_type=NotificationType.SYSTEM,
        dedupe_key="auto:123:ts1"
    )
    notif2 = service.create_notification("user_dedupe", req2)
    
    assert notif1.id == notif2.id
    assert notif2.title == "Dedupe Test"  # Returns original

def test_notification_state_transitions(service, db):
    req = NotificationCreate(
        title="State Trans",
        body="Body",
        notification_type=NotificationType.SYSTEM
    )
    notif = service.create_notification("user_state", req)
    assert notif.status == NotificationStatus.PENDING
    
    # Delivery
    success = service.send_notification("user_state", notif.id)
    # Using mock provider so it succeeds
    assert success == True
    
    fetched = service.get_notification("user_state", notif.id)
    assert fetched.status == NotificationStatus.SENT
    
    # Mark read
    assert service.mark_read("user_state", notif.id) == True
    fetched = service.get_notification("user_state", notif.id)
    assert fetched.status == NotificationStatus.READ
    assert fetched.read_at is not None

def test_notification_cancel(service, db):
    req = NotificationCreate(
        title="Cancel Trans",
        body="Body",
        notification_type=NotificationType.SYSTEM,
        scheduled_at=datetime.utcnow() + timedelta(days=1)
    )
    notif = service.create_notification("user_cancel", req)
    assert notif.status == NotificationStatus.SCHEDULED
    
    assert service.cancel_notification("user_cancel", notif.id) == True
    fetched = service.get_notification("user_cancel", notif.id)
    assert fetched.status == NotificationStatus.CANCELLED
    assert fetched.is_active == False

def test_notification_send_failure(service, db):
    req = NotificationCreate(
        title="Fail Trans",
        body="Body",
        notification_type=NotificationType.SYSTEM
    )
    notif = service.create_notification("user_fail", req)
    
    # Temporarily monkey patch mock provider to fail
    from app.notifications.delivery import delivery_provider
    original_send = delivery_provider.send
    def mock_fail(u, p): raise Exception("Network error")
    delivery_provider.send = mock_fail
    
    try:
        success = service.send_notification("user_fail", notif.id)
        assert success == False
        fetched = service.get_notification("user_fail", notif.id)
        assert fetched.status == NotificationStatus.FAILED
        assert fetched.failure_count == 1
        assert "Network error" in fetched.last_error
    finally:
        delivery_provider.send = original_send

def test_capability_create(service, db):
    handlers = registry.get_handlers("NOTIFICATION_CREATE")
    assert handlers is not None
    executor, verifier = handlers
    
    args = {
        "title": "Cap Notif",
        "body": "from capability",
        "notification_type": "AI_MESSAGE",
        "priority": "HIGH"
    }
    # User ID defaults to MOCK_USER_ID in registry handler
    res = executor(args)
    assert res["status"] == "success"
    
    nid = res["notification_id"]
    from app.capabilities.registry import MOCK_USER_ID
    notif = service.get_notification(MOCK_USER_ID, nid)
    assert notif.title == "Cap Notif"
    assert notif.priority == NotificationPriority.HIGH

def test_capability_read_list_mark_read(service, db):
    from app.capabilities.registry import MOCK_USER_ID
    # create
    notif = service.create_notification(MOCK_USER_ID, NotificationCreate(title="Test", body="body", notification_type=NotificationType.SYSTEM))
    
    # search
    h_search = registry.get_handlers("NOTIFICATION_SEARCH")[0]
    res_search = h_search({})
    assert any(n["id"] == notif.id for n in res_search["notifications"])
    
    # read
    h_read = registry.get_handlers("NOTIFICATION_READ")[0]
    res_read = h_read({"id": notif.id})
    assert res_read["notification"]["id"] == notif.id
    
    # mark read
    h_mark = registry.get_handlers("NOTIFICATION_MARK_READ")[0]
    res_mark = h_mark({"id": notif.id})
    assert res_mark["status"] == "success"
    
    db.expire_all()
    notif_fetched = service.get_notification(MOCK_USER_ID, notif.id)
    assert notif_fetched.status == NotificationStatus.READ

def test_process_pending_notifications(service, db):
    req = NotificationCreate(
        title="Pending Process Test",
        body="Should be sent",
        notification_type=NotificationType.SYSTEM
    )
    notif = service.create_notification("user_pending", req)
    
    service.process_pending_notifications()
    
    fetched = service.get_notification("user_pending", notif.id)
    # Because process_pending_notifications doesn't constrain by user currently (it queries all pending)
    # it should pick it up and send it.
    assert fetched.status == NotificationStatus.SENT

