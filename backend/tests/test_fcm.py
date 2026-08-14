import pytest
from unittest.mock import patch, MagicMock
from app.notifications.fcm import FCMNotificationDeliveryProvider
from app.models.device import DeviceTokenModel

@pytest.fixture
def mock_db():
    db = MagicMock()
    return db

@patch('app.notifications.fcm.firebase_initialized', True)
@patch('app.notifications.fcm.messaging')
@patch('app.notifications.fcm.DeviceTokenRepository')
@patch('app.notifications.fcm.SessionLocal')
def test_fcm_provider_sends_multicast(mock_session, mock_repo, mock_messaging):
    # Setup mock tokens
    mock_db = MagicMock()
    mock_session.return_value.__enter__.return_value = mock_db
    
    repo_instance = mock_repo.return_value
    token = DeviceTokenModel(fcm_token="token123")
    repo_instance.get_active_tokens.return_value = [token]
    
    # Setup mock response
    mock_response = MagicMock()
    mock_response.success_count = 1
    mock_response.failure_count = 0
    mock_messaging.send_multicast.return_value = mock_response

    provider = FCMNotificationDeliveryProvider()
    
    payload = {
        "id": "1",
        "title": "Test",
        "body": "Body",
        "type": "TASK",
        "priority": "HIGH"
    }
    
    success = provider.send("user1", payload)
    
    assert success is True
    mock_messaging.send_multicast.assert_called_once()
    
    # Verify payload format is correct strings only
    call_kwargs = mock_messaging.MulticastMessage.call_args[1]
    assert call_kwargs["data"]["notification_id"] == "1"
    assert call_kwargs["data"]["title"] == "Test"


@patch('app.notifications.fcm.firebase_initialized', True)
@patch('app.notifications.fcm.messaging')
@patch('app.notifications.fcm.DeviceTokenRepository')
@patch('app.notifications.fcm.SessionLocal')
def test_fcm_provider_handles_invalid_token(mock_session, mock_repo, mock_messaging):
    mock_db = MagicMock()
    mock_session.return_value.__enter__.return_value = mock_db
    
    repo_instance = mock_repo.return_value
    token = DeviceTokenModel(fcm_token="invalid_token")
    repo_instance.get_active_tokens.return_value = [token]
    
    mock_response = MagicMock()
    mock_response.success_count = 0
    mock_response.failure_count = 1
    
    # Create an exception with the correct code
    mock_exception = MagicMock()
    mock_exception.code = "messaging/invalid-registration-token"
    
    mock_send_resp = MagicMock()
    mock_send_resp.success = False
    mock_send_resp.exception = mock_exception
    
    mock_response.responses = [mock_send_resp]
    mock_messaging.send_multicast.return_value = mock_response

    provider = FCMNotificationDeliveryProvider()
    
    payload = {"id": "1"}
    success = provider.send("user1", payload)
    
    assert success is False
    # Verify that the invalid token was deactivated
    repo_instance.deactivate_token.assert_called_once_with("invalid_token")

@patch('app.notifications.fcm.firebase_initialized', False)
def test_fcm_provider_fails_if_not_initialized():
    provider = FCMNotificationDeliveryProvider()
    success = provider.send("user1", {})
    assert success is False
