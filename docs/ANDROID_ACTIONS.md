# Android Action System

The Android Action System establishes a secure bridge between AURA's AI Orchestrator backend and physical Android device capabilities.

## Architecture

The system operates across a strict boundary:

1. **AI Output**: Emits a generic `ANDROID_ALARM_CREATE` capability.
2. **Backend Gateway**: Validates the JSON schema, checks authorization policies, and returns a `client_action_required` suspension state.
3. **Android Client**: Receives the suspended tool call via the `/ai/converse` protocol.
4. **Android Action Registry**: Looks up the localized Kotlin handler (`AlarmAction`).
5. **Android Validation**: Independently validates arguments (`hour`, `minute`).
6. **Android Authorization**: Validates that required OS permissions (e.g. `SET_ALARM`) are granted.
7. **Android Execution**: Constructs a secure Intent (`AlarmClock.ACTION_SET_ALARM`).
8. **Verification**: Assesses execution success.
9. **Result Propagation**: Android POSTs the result back to the backend Orchestrator, which injects the verification trace into the context and resumes AI generation.

## Implemented Capabilities

### ANDROID_ALARM_CREATE
- **Risk Level**: `LOW`
- **Permission**: `com.android.alarm.permission.SET_ALARM`
- **Execution API**: `AlarmClock.ACTION_SET_ALARM`
- **Verification**: `NOT_VERIFIABLE` (The Android standard alarm intent does not provide a definitive programmatic callback to guarantee the external clock app persisted the alarm).

## Validation & Security
Validation is performed twice: once on the backend to protect server state, and once on the Android client to protect the device boundary. The system explicitly maps stable capability IDs to strongly typed Kotlin classes, preventing arbitrary Intent execution or reflection-based exploits.
