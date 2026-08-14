import os
import logging

logger = logging.getLogger(__name__)

class NotificationDeliveryProvider:
    def send(self, user_id: str, payload: dict) -> bool:
        raise NotImplementedError

class MockNotificationDeliveryProvider(NotificationDeliveryProvider):
    def __init__(self):
        self.sent_notifications = []

    def send(self, user_id: str, payload: dict) -> bool:
        logger.info(f"Mock delivery for {user_id}: {payload.get('title', '')}")
        self.sent_notifications.append((user_id, payload))
        return True

FCM_ENABLED = os.getenv("FCM_ENABLED", "false").lower() == "true"

if FCM_ENABLED:
    from app.notifications.fcm import FCMNotificationDeliveryProvider
    delivery_provider = FCMNotificationDeliveryProvider()
    logger.info("Using FCMNotificationDeliveryProvider")
else:
    delivery_provider = MockNotificationDeliveryProvider()
    logger.info("Using MockNotificationDeliveryProvider")
