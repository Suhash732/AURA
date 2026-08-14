# Device Registration API

## Overview

To route push notifications to specific physical devices, AURA requires a secure and consistent device registry. Milestone 17 introduces the Device Registration capability.

## Backend Implementation

The backend provides a `/devices` API domain that maps an abstract `user_id` to multiple physical device tokens.

### Database Models
- **DeviceTokenModel (`device_tokens`)**: Stores `id`, `user_id`, `device_id`, `fcm_token`, `platform` (e.g., android), `app_version`, `is_active`, `last_seen_at`.
- When a device registers an existing token, the system updates `last_seen_at`.
- When a new device claims an `fcm_token` belonging to another device, the old token is deduplicated (deactivated) to prevent split-brain delivery.

### API Endpoints
1. `POST /devices/register`
   - Payload: `{"device_id": "uuid", "fcm_token": "token", "platform": "android", "app_version": "1.0"}`
   - Action: Registers or updates the FCM token for the device.
2. `DELETE /devices/{device_id}`
   - Action: Unregisters the device, preventing future push deliveries.
3. `POST /devices/{device_id}/heartbeat`
   - Action: Updates `last_seen_at`. Useful for garbage-collecting stale devices in the future.

## Android Client Implementation

The Android client handles device identity via `DeviceIdManager`:
- A persistent `UUID` is generated on the first run and stored in `SharedPreferences`.
- This `device_id` survives app restarts but is reset if the user clears app data.
- When `AuraFirebaseMessagingService.onNewToken(token)` fires, the client seamlessly invokes `/devices/register` in the background to ensure the backend always has the latest routing information.
