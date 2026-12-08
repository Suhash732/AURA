import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from app.core.database import Base
from app.repositories.device_token import DeviceTokenRepository
from app.models.device import DeviceTokenModel

@pytest.fixture
def db_session():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    Session = sessionmaker(bind=engine)
    session = Session()
    yield session
    session.close()

def test_device_registration(db_session):
    repo = DeviceTokenRepository(db_session)
    token = repo.register_token("user1", "dev1", "token123", "android", "1.0")
    
    assert token.user_id == "user1"
    assert token.device_id == "dev1"
    assert token.fcm_token == "token123"
    assert token.enabled is True

def test_duplicate_device_registration_updates_token(db_session):
    repo = DeviceTokenRepository(db_session)
    repo.register_token("user1", "dev1", "token123", "android", "1.0")
    
    # Token rotation
    token = repo.register_token("user1", "dev1", "token456", "android", "1.0")
    
    assert token.fcm_token == "token456"
    assert len(repo.get_active_tokens("user1")) == 1

def test_token_deduplication_deactivates_others(db_session):
    repo = DeviceTokenRepository(db_session)
    repo.register_token("user1", "dev1", "token123", "android")
    
    # Another device gets the same token (e.g. app clone or restore)
    repo.register_token("user2", "dev2", "token123", "android")
    
    # User1's token should be deactivated
    tokens1 = db_session.query(DeviceTokenModel).filter_by(user_id="user1", device_id="dev1").first()
    assert tokens1.enabled is False
    
    # User2's token should be active
    tokens2 = db_session.query(DeviceTokenModel).filter_by(user_id="user2", device_id="dev2").first()
    assert tokens2.enabled is True

def test_deactivate_token(db_session):
    repo = DeviceTokenRepository(db_session)
    repo.register_token("user1", "dev1", "token123", "android")
    
    repo.deactivate_token("token123")
    
    assert len(repo.get_active_tokens("user1")) == 0

