import os
import json
import logging
import firebase_admin
from firebase_admin import credentials, messaging
from app.notifications.delivery import NotificationDeliveryProvider
from app.repositories.device_token import DeviceTokenRepository
from app.core.database import SessionLocal

logger = logging.getLogger(__name__)

# Initialize Firebase if enabled and credentials exist
FCM_ENABLED = os.getenv("FCM_ENABLED", "false").lower() == "true"
FCM_CREDENTIALS_JSON = os.getenv("FCM_CREDENTIALS_JSON", "")

firebase_initialized = False
if FCM_ENABLED:
    if FCM_CREDENTIALS_JSON:
        try:
            cred_dict = json.loads(FCM_CREDENTIALS_JSON)
            cred = credentials.Certificate(cred_dict)
            firebase_admin.initialize_app(cred)
            firebase_initialized = True
            logger.info("Firebase Admin initialized successfully.")
        except Exception as e:
            logger.error(f"Failed to initialize Firebase Admin with FCM_CREDENTIALS_JSON: {e}")
            raise RuntimeError(f"FCM_ENABLED is true but credentials failed: {e}")
    else:
        logger.error("FCM_ENABLED is true but FCM_CREDENTIALS_JSON is missing.")
        raise RuntimeError("FCM_ENABLED is true but FCM_CREDENTIALS_JSON is missing.")


class FCMNotificationDeliveryProvider(NotificationDeliveryProvider):
    
    def send(self, user_id: str, payload: dict) -> bool:
        if not firebase_initialized:
            logger.error("Attempted to send FCM but Firebase is not initialized.")
            return False
            
        # Get active device tokens for user
        with SessionLocal() as db:
            repo = DeviceTokenRepository(db)
            devices = repo.get_active_tokens(user_id)
            
            if not devices:
                logger.warning(f"No active devices for user {user_id}. Skipping FCM push.")
                return True # Technically delivered as there are no devices
                
            # Construct bounded payload
            # We must only send string values in data payload for FCM
            fcm_data = {
                "type": "AURA_NOTIFICATION",
                "notification_id": str(payload.get("id", "")),
                "notification_type": str(payload.get("type", "")),
                "priority": str(payload.get("priority", "")),
                "title": str(payload.get("title", "")),
                "body": str(payload.get("body", "")),
                "version": "1"
            }
            
            # Use MulticastMessage for multiple devices
            tokens = [d.fcm_token for d in devices]
            message = messaging.MulticastMessage(
                data=fcm_data,
                tokens=tokens
            )
            
            try:
                response = messaging.send_multicast(message)
                logger.info(f"FCM Sent: {response.success_count} success, {response.failure_count} failed")
                
                # Handle invalid tokens
                if response.failure_count > 0:
                    for idx, resp in enumerate(response.responses):
                        if not resp.success:
                            # Classify non-retryable errors
                            if resp.exception and resp.exception.code in ["messaging/invalid-registration-token", "messaging/registration-token-not-registered"]:
                                invalid_token = tokens[idx]
                                logger.info(f"Deactivating invalid FCM token: {invalid_token}")
                                repo.deactivate_token(invalid_token)
                                
                return response.success_count > 0
                
            except Exception as e:
                logger.error(f"FCM Delivery failed: {e}")
                return False

