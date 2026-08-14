# Real Wake Word Integration

## Overview

AURA V1.0 utilizes Picovoice Porcupine (`ai.picovoice:porcupine-android`) as its primary, on-device production wake-word engine. By processing audio entirely on the local device, it guarantees zero-latency activation and preserves user privacy by ensuring no raw microphone stream is ever uploaded to the cloud prior to explicit activation.

## Architecture

1. **Local Processing**: `PorcupineWakeWordDetector` owns the wake-word initialization and lifecycle. 
2. **Provider Factory**: `WakeWordDetectorFactory` abstracts the wake-word implementation. The backend configuration (`VoiceConfig`) selects the provider.
3. **Graceful Fallback**: If `PORCUPINE_ACCESS_KEY` is missing, the engine gracefully fails initialization, notifying the system that the real wake-word provider is unavailable, ensuring that the system never silently downgrades to a mock implementation in a production environment.

## Microphone Ownership Serialization

The AURA architecture strictly enforces serialized microphone ownership to prevent the wake-word engine and the speech-to-text (STT) engine from competing for audio focus.

* **Monitoring**: `PorcupineWakeWordDetector` owns the microphone.
* **Activation**: When "Hey AURA" is detected, `PorcupineWakeWordDetector.pause()` releases the microphone.
* **Listening**: `AuraSpeechRecognizer` acquires the microphone and captures the user's command.
* **Speaking**: TTS executes the response.
* **Resuming**: After TTS completes (or if interrupted), `PorcupineWakeWordDetector.resume()` re-acquires the microphone.

## Configuration & Credentials

Do **not** commit the Picovoice AccessKey to source control.

1. Ensure a valid `local.properties` file exists in the `android/` directory:
   ```properties
   WAKE_WORD_ACCESS_KEY=YOUR_PICOVOICE_ACCESS_KEY
   ```
2. The Gradle build system (`build.gradle.kts`) securely extracts this key and injects it into `BuildConfig.PORCUPINE_ACCESS_KEY`.
3. If no key is provided, the wake-word engine will log `WakeWordProviderUnavailable`.

## Battery and Performance

Since Porcupine is highly optimized for edge devices, it consumes negligible CPU resources. The `AuraVoiceService` runs as a foreground service, adhering to Android 14+ constraints for background microphone execution, displaying a persistent notification while the wake-word engine is active.
