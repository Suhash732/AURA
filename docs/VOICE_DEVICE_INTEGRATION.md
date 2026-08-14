# Voice Device Integration

This document outlines the architecture for integrating on-device Wake Word engines, capturing audio via foreground services, and processing STT and TTS on the device without leaking intelligence into the Android application.

## Current State

- **STT**: Implemented (Native `SpeechRecognizer`)
- **TTS**: Implemented (Native `TextToSpeech`)
- **Voice State Machine**: Implemented (`AuraVoiceSessionManager.kt`)
- **Foreground Service**: Implemented (`AuraVoiceService.kt`)
- **Barge-in**: Implemented (Interrupts TTS queue instantly to transition to listening).
- **Mock Wake Word**: Implemented (`MockWakeWordDetector.kt`). Used for deterministic testing in CI pipelines.
- **Real Wake Word**: **DEFERRED**

## Real Wake Word Requirements (Deferred)

The `PorcupineWakeWordDetector.kt` stub acts as the boundary for the real Wake Word implementation. To complete the integration, a developer must:

1. **Obtain Supported SDK**: e.g., Picovoice Porcupine Android SDK.
2. **Obtain Credentials**: Provide a valid Access Key for initialization.
3. **Download Model Assets**: Place the compiled `.ppn` wake-word model files into the Android assets directory.
4. **Android Dependency**: Add `implementation 'ai.picovoice:porcupine-android:3.0.0'` (or equivalent) to `build.gradle.kts`.
5. **Testing Requirements**:
   - Physical device verification of microphone capture during locked/background states.
   - Battery/CPU profiling over a 24-hour always-on period.
   - OS-specific constraints testing (e.g., Android 14+ strict background microphone access).

## Privacy

The architecture mandates **100% Local Wake-Word Processing**.
- `AURA` does **not** stream continuous raw microphone audio to the backend.
- The microphone is only opened for STT capture *after* the local wake word triggers `onWakeWordDetected`.

## Permissions & Lifecycle

- Requires `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MICROPHONE`.
- Exposes an ongoing notification when hands-free mode is enabled, giving the user explicit control to terminate it.
- Re-binds robustly across configuration changes.
