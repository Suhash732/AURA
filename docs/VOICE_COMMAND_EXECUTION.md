# Voice Command Execution

This document describes the end-to-end lifecycle of a voice command in the AURA AI foundation application.

## 1. Voice Command Lifecycle
A typical voice command follows a strict lifecycle managed by the Android client and the backend AI orchestrator:
1. **WAKE_WORD_DETECTED**: Triggered when the microphone detects "Hey Aura".
2. **LISTENING**: The `AuraSpeechRecognizer` activates to capture the user's spoken command.
3. **PROCESSING**: The captured transcript is sent to the backend `/ai/converse` endpoint.
4. **CLIENT_ACTION_REQUIRED**: If the AI determines an action must be executed on the physical device (e.g. setting an alarm), it returns a `ToolCall` and pauses the generation.
5. **DEVICE ACTION**: The `DeviceCapabilityExecutor` locates the correct handler for the capability, executes it, and collects the result.
6. **TOOL RESULT**: The Android client sends the `ClientActionResult` back to the backend.
7. **SPEAKING**: The AI resumes generation to provide a conversational response, which is fed to the TTS engine.

## 2. Wake-Word → Command Pipeline
- The `AndroidSpeechWakeWordDetector` uses Android's built-in speech recognition to constantly monitor for the trigger phrase ("Hey Aura").
- Upon detection (including fuzzy matches like "Yara"), it immediately signals the `AuraVoiceSessionManager`.
- If a command is spoken inline with the wake word (e.g., "Hey Aura set my alarm for 5 PM"), the inline command is extracted and sent straight to the processing state, avoiding a redundant second listening phase.

## 3. Capability Execution Architecture
Capabilities map conversational intents to real Android system actions.
- **Registry**: `DeviceCapabilityRegistry` maps string constants like `ANDROID_ALARM_CREATE` to instances of `DeviceCapabilityHandler`.
- **Executor**: `DeviceCapabilityExecutor` receives the `ClientToolCall` from the backend, queries the registry, and calls `execute()` on the resolved handler.
- **Handler**: e.g., `AlarmCapabilityHandler`, parses arguments, performs Android permission checks, validates data, and invokes standard Android Intents.

## 4. ANDROID_ALARM_CREATE
The `ANDROID_ALARM_CREATE` capability uses the standard Android `AlarmClock.ACTION_SET_ALARM` intent to delegate alarm creation to the user's default clock app. This intent is essentially "fire-and-forget", meaning it doesn't provide a direct callback upon success. The handler assumes success if the intent successfully resolves to a clock activity.

## 5. Time Parsing Rules (Backend Mock)
The `MockAIProvider` parses natural language to extract the hour and minute using regex patterns. It supports:
- "set my alarm to 5 o'clock" -> 05:00
- "set my alarm to 5.0 clock" -> 05:00
- "set my alarm to 05:00" -> 05:00
- "set an alarm for 5" -> 05:00

## 6. AM/PM Conversion
If the transcript includes explicit modifiers (AM/PM/a.m./p.m.):
- **PM**: Hours < 12 have 12 added to them (e.g., 5 PM -> 17:00).
- **AM**: 12 AM is converted to 00:00.
- **Unspecified**: The existing AURA development convention defaults to the exact hour parsed, effectively treating "5" as 5 AM.

## 7. Client-Action Continuation
When the device action completes, the `AuraVoiceSessionManager` POSTs the `ClientActionResult` back to `/ai/converse`. The backend receives the tool result, processes it, and generates a conversational confirmation like "Action completed successfully," which is then spoken by the device TTS.

## 8. Error Handling
The `AlarmCapabilityHandler` returns structured errors instead of crashing the client:
- **Invalid arguments**: Returns `DeviceErrors.INVALID_ARGUMENTS` if hours aren't 0-23 or minutes aren't 0-59.
- **Missing permissions**: Returns `DeviceErrors.PERMISSION_DENIED` if `com.android.alarm.permission.SET_ALARM` is missing.
- **No handler app**: Returns `DeviceErrors.OS_ERROR` if the device lacks a clock app to handle the intent.

## 9. Physical Testing Procedure
1. Connect an Android device and authorize ADB.
2. Install the debug APK.
3. Open AURA and grant necessary microphone and alarm permissions.
4. Speak "Hey Aura" and verify it enters listening mode.
5. Speak "Set my alarm to 5 o'clock" and verify the native clock application opens with the time set to 5:00 AM.