# FCM Notification Engine

## Overview

The FCM Notification Engine establishes a production-grade notification delivery architecture for AURA V1.0. It bridges AURA's backend Capability Gateway and Context Engine with the user's physical Android device via Firebase Cloud Messaging (FCM), ensuring that all automated events, task reminders, and system notifications are reliably delivered out-of-band.

## Architectural Boundaries

AURA strictly enforces capability-based security. The Notification Engine is no exception:
1. **No LLM direct access:** The LLM cannot form JSON payloads for FCM or invoke the Firebase SDK.
2. **Capability Gateway enforcement:** All notifications are generated either by explicit Tool calls passing through the Capability Gateway, or by background system events (like Automation completion).
3. **Android isolation:** The Android client remains a pure execution endpoint. It displays the UI via `NotificationManager` but does not run logic based on push contents (e.g., it does not execute Intents based on arbitrary payload commands).

### Delivery Pipeline
`Automation / Task / Goal → Notification Service → Delivery Provider (FCM) → Firebase Cloud Messaging → Android FirebaseMessagingService → Room Database Sync → Android NotificationManager`

## Backend Implementation

- **NotificationService (`app/services/notification.py`)**: Manages the lifecycle of notifications (PENDING, SCHEDULED, SENDING, SENT, FAILED, READ, DISMISSED, CANCELLED).
- **FCMProvider (`app/notifications/fcm.py`)**: A delivery interface that implements Firebase Admin SDK `messaging.send_multicast`. It extracts active tokens from the Device Registry and forwards the strictly-typed notification payload.
- **Delivery Strategy (`app/notifications/delivery.py`)**: Conditionally loads `FCMNotificationDeliveryProvider` if `FCM_ENABLED` is true and credentials exist; otherwise falls back to a Mock Provider.

## Android Client Implementation

- **AuraFirebaseMessagingService (`com.aura.ai.fcm.AuraFirebaseMessagingService`)**: Inherits from `FirebaseMessagingService`. Handles `onNewToken` for dynamic token refresh and `onMessageReceived` for incoming pushes.
- **Local Deduplication**: To handle network retries, incoming notifications are deduplicated against the local Room database (`NotificationDao.exists()`).
- **AuraNotificationManager (`com.aura.ai.notifications.AuraNotificationManager`)**: Maps priorities to Android `NotificationChannel`s and displays system-level push notifications with Intent hooks for "Read" and "Dismiss" actions.
- **Offline Sync**: When the Notification UI is opened, `NotificationScreen` synchronizes missed notifications from the backend API into the Room database.

## Security & Privacy
No sensitive memory or unencrypted conversational data is transmitted via FCM. The push payload is limited to UI-necessary fields (`id`, `title`, `body`, `type`, `priority`).
