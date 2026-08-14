# AURA Device Context Architecture (Milestone 19)

## Overview

Milestone 19 adds a secure, read-only **Device Context Engine** to AURA. It allows the LLM to understand Android device state (battery, network, connectivity, power mode, screen, and optionally location) without ever having direct access to Android APIs.

## Architecture

```
Voice → STT → /ai/converse
                    ↓
           OrchestratorRequestDto
           + metadata.device_context  ← DeviceContextSnapshotProvider (lightweight ambient)
                    ↓
           Context Engine formats it into system prompt
                    ↓
                LLM reasons
                    ↓
   (optional) AI requests DEVICE_*_READ capability
                    ↓
          Capability Gateway → client_action_required
                    ↓
      DeviceCapabilityExecutor → DeviceContextExecutor
                    ↓
       DeviceContextCapabilityRegistry
                    ↓
    Provider (Battery/Network/Screen/Power/Location)
                    ↓
      ToolResult → /ai/converse → LLM → TTS
```

## Capability IDs

| ID | Description | client_side | Permission |
|----|-------------|-------------|------------|
| `DEVICE_BATTERY_READ` | Battery level, charging state, saver mode | ✅ | None (BatteryManager sticky) |
| `DEVICE_NETWORK_READ` | Transport type, Wi-Fi/cellular, metered | ✅ | ACCESS_NETWORK_STATE |
| `DEVICE_CONNECTIVITY_READ` | ONLINE / OFFLINE / LIMITED / UNKNOWN | ✅ | ACCESS_NETWORK_STATE |
| `DEVICE_POWER_MODE_READ` | Battery saver enabled/disabled | ✅ | None |
| `DEVICE_SCREEN_STATE_READ` | Screen on, interactive | ✅ | None |
| `DEVICE_LOCATION_READ` | Lat/lon on-demand (permission-guarded) | ✅ | ACCESS_COARSE/FINE_LOCATION |

## Device Context Snapshot

A lightweight snapshot is attached to every `/ai/converse` request in `metadata.device_context`. This enables the LLM to answer simple questions ("what's my battery?") without a capability round-trip.

```json
{
  "timestamp": "2026-08-13T12:00:00Z",
  "timestamp_millis": 1723550400000,
  "battery": { "percentage": 18, "charging": false, "charging_type": "NONE", "battery_saver_enabled": false },
  "network": { "transport": "WIFI", "wifi_connected": true, "cellular_connected": false, "validated": true, "metered": false },
  "connectivity": { "state": "ONLINE" },
  "power_mode": { "battery_saver_enabled": false },
  "screen": { "interactive": true, "screen_on": true }
}
```

> **Location is excluded from the snapshot.** It is fetched exclusively on-demand via `DEVICE_LOCATION_READ`.

## Freshness Policy

Snapshot age is tracked via `timestamp_millis`. The backend or future automation engine can classify context as:

| Status | Age |
|--------|-----|
| `FRESH` | ≤ 30 seconds |
| `STALE` | 31–120 seconds |
| `EXPIRED` | > 120 seconds |

Thresholds are defined in `DeviceContextFreshnessPolicy` and are configurable without modifying call sites.

## Privacy Model

### Network
- ❌ SSID not exposed
- ❌ MAC address not exposed
- ❌ Local IP address not exposed
- ✅ Only transport type, validated state, and metered flag

### Location
- ❌ Never logged to standard `Log.*` at INFO/DEBUG level
- ❌ Never persisted to Room database
- ❌ Never transmitted unless user explicitly requests a location-aware operation
- ✅ Permission checked before any location access
- ✅ Returns `PERMISSION_REQUIRED` if no permission granted
- ✅ Marks stale results clearly (> 5 minutes old)
- ✅ One-shot retrieval only — no continuous tracking

## Permissions

Declared in `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

**AURA never silently requests permissions.** If a capability is invoked without the required permission, it returns a structured error with `errorCode = PERMISSION_DENIED` or a `PERMISSION_REQUIRED` status. The LLM can then inform the user verbally.

## Key Files

### Backend
- `backend/app/capabilities/registry.py` — 6 new `client_side=True` capabilities registered
- `backend/app/context/models.py` — `DeviceContextSnapshot`, `BatterySnapshot`, etc.
- `backend/app/context/collector.py` — parses `device_context_raw` from request metadata
- `backend/app/context/formatter.py` — formats device context into the LLM system prompt
- `backend/app/orchestrator/orchestrator.py` — extracts `metadata.device_context` and passes it to ContextEngine
- `backend/tests/test_device_context.py` — 17 passing tests

### Android
- `device/context/DeviceContextModels.kt` — typed DTOs for all domains + freshness policy
- `device/context/providers/BatteryContextProvider.kt`
- `device/context/providers/NetworkContextProvider.kt`
- `device/context/providers/PowerModeContextProvider.kt`
- `device/context/providers/ScreenContextProvider.kt`
- `device/context/providers/LocationContextProvider.kt` — privacy-first, one-shot
- `device/context/DeviceContextCapabilityRegistry.kt` — static, deterministic mapping
- `device/context/DeviceContextExecutor.kt` — execution boundary, no arbitrary dispatch
- `device/context/DeviceContextSnapshotProvider.kt` — lightweight ambient snapshot
- `device/DeviceCapabilityExecutor.kt` — updated to route context capabilities
- `device/DevicePermissionManager.kt` — updated with location permission entries
- `voice/AuraVoiceSessionManager.kt` — injects snapshot into every request
- `ui/device/DeviceCapabilitiesScreen.kt` — updated UI with context capability status
- `AndroidManifest.xml` — added `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `ACCESS_NETWORK_STATE`

## Security Audit Findings
- ❌ No `eval()`, `exec()`, `Runtime.getRuntime()`, `ProcessBuilder`, `shell=True`
- ❌ No reflection-based capability dispatch
- ❌ No arbitrary Android Intent execution
- ❌ No Firebase credentials in Android code
- ❌ No Porcupine AccessKey in committed code
- ❌ No location coordinates in log statements
- ❌ No cross-user context leakage (user_id isolation maintained by backend)
- ✅ All 6 capabilities strictly `client_side=True`
- ✅ Backend never executes these capabilities directly
