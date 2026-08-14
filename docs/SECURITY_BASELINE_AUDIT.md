# SECURITY BASELINE AUDIT
**AURA V1.0 — Milestone 20**

## Authentication Boundaries
- **Current Behavior:** Authentication is entirely mocked. The `get_current_user_id()` function in routers (e.g., `tasks.py`, `goals.py`) statically returns `"demo-user"`. 
- **Finding:** Endpoints in `devices.py` and `notifications.py` accept `user_id` as a default string parameter (`user_id: str = MOCK_USER_ID`). This is an IDOR vulnerability because FastAPI maps this to a query parameter, allowing clients to pass `?user_id=target_user` and manipulate other users' data.
- **Severity:** CRITICAL
- **Recommended Fix:** Refactor all endpoints to use `Depends(get_current_user_id)`. Do not accept `user_id` from the request body or query string.

## Authorization & Capability Execution
- **Current Behavior:** `app/capabilities/authorization.py` hardcodes an `allowed_permissions` list that only includes memory and basic task permissions.
- **Finding:** Device context and management capabilities (e.g., `DEVICE_ACCESS`, `MANAGE_AUTOMATION`) are missing. The capability gateway correctly validates JSON schemas, but the schemas lack string length limits.
- **Severity:** HIGH
- **Recommended Fix:** Expand `allowed_permissions` to accurately reflect the actual capability manifest. Add Pydantic string bounds (`max_length`).

## Input Validation & Pydantic
- **Current Behavior:** Pydantic models validate types but lack bounds. 
- **Finding:** `TaskCreate`, `GoalCreate`, `MemoryCreate`, etc., accept unbounded strings. Orchestrator can receive massive payloads.
- **Severity:** MEDIUM
- **Recommended Fix:** Add `max_length=2000` to descriptions/facts and `max_length=255` to titles. 

## Request Limits & Rate Limiting
- **Current Behavior:** No request size limits or rate limits are configured in FastAPI.
- **Finding:** Susceptible to resource exhaustion and excessive token consumption via the LLM API.
- **Severity:** HIGH
- **Recommended Fix:** Add a lightweight request-size limit middleware and basic API rate limiting (or at least document it as a required production control).

## Automation Execution
- **Current Behavior:** The automation scheduler loops locally. The triggers and actions map directly to capability IDs.
- **Finding:** No dynamic code execution (`eval`/`exec`) is present in the automation framework, which is secure by design. However, the scheduler needs graceful exception handling to prevent it from crashing the process.
- **Severity:** LOW
- **Recommended Fix:** Add top-level try/catch blocks within the scheduler loop.

## FCM and Notification Paths
- **Current Behavior:** FCM securely uses `firebase-admin` credentials passed via the environment (`FCM_CREDENTIALS_JSON`). 
- **Finding:** FCM payloads are purely data payloads (`"type": "AURA_NOTIFICATION"`). Android handles them safely by routing through predefined channel paths in `AuraNotificationManager.kt`. Pending intents are `FLAG_IMMUTABLE`. 
- **Severity:** INFORMATIONAL
- **Recommended Fix:** Maintain current architecture.

## Device Context Privacy
- **Current Behavior:** Location uses `LocationManager`, and requires runtime permissions. No coordinates are logged.
- **Finding:** Good privacy model; location is never included in the ambient snapshot.
- **Severity:** SAFE
- **Recommended Fix:** None.

## Static Analysis (eval, exec, shell=True)
- **Current Behavior:** No `eval`, `exec`, or `subprocess.run(shell=True)` was found in the application source files.
- **Finding:** Application does not construct arbitrary code.
- **Severity:** SAFE
- **Recommended Fix:** None.

## Android Exported Components
- **Current Behavior:** The `AndroidManifest.xml` correctly exports `MainActivity` and `AuraFirebaseMessagingService`, while keeping `NotificationReceiver` and `AuraVoiceService` restricted (`exported="false"`).
- **Finding:** Component exposure is minimized.
- **Severity:** SAFE
- **Recommended Fix:** None.

## Conclusion
The core architecture is solid, but the implementation lacks production hardening, specifically around input validation, strict dependency injection for user isolation (IDOR), and request limits. These will be addressed in Milestone 20.
