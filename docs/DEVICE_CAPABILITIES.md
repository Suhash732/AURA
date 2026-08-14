# AURA Device Capabilities Framework (Milestone 16)

The Device Capability Framework provides a secure bridge allowing the backend to trigger native Android actions.

## Overview
AURA enforces a strict boundary between the intelligence (backend) and execution (Android client). When a tool requires execution on the client, the backend Orchestrator returns a `client_action_required` status to the Android client. The Android `AuraVoiceSessionManager` passes this call to the `DeviceCapabilityExecutor`, which manages permissions, routing, and execution. The client then recurses with the result back to the backend.

## Security Rules
1. **No Arbitrary Intents**: Capabilities are strictly enumerated (`DEVICE_CALENDAR_READ`, `DEVICE_PHONE_DIAL`, etc.).
2. **Result Isolation**: The Android client never returns stack traces to the LLM. It returns well-formed `ClientActionResult` objects.
3. **No Direct Execution**: The LLM does not execute capabilities. The backend Orchestrator merely instructs the Android client to execute them.
4. **Limits**: Calendar and Contacts search results are capped at `MAX_CALENDAR_RESULTS = 20`.
5. **Confirmation**: Destructive operations like `DEVICE_CALENDAR_DELETE` enforce `requires_confirmation = True` at the capability registry level.

## Implemented Capabilities
- `DEVICE_CALENDAR_READ`
- `DEVICE_CALENDAR_SEARCH`
- `DEVICE_CALENDAR_CREATE`
- `DEVICE_CALENDAR_UPDATE`
- `DEVICE_CALENDAR_DELETE` (Requires Confirmation)
- `DEVICE_CONTACT_READ`
- `DEVICE_CONTACT_SEARCH`
- `DEVICE_PHONE_DIAL`
