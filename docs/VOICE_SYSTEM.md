# AURA Voice System

The AURA Voice System (Milestone 10) adds real Android-native voice interactions to the existing text-based AI orchestration loop.

## Architecture
The Voice System is strictly an Input/Output layer. It does NOT contain its own AI logic, tool execution paths, or capability checks. The lifecycle guarantees strict security boundaries.

### 1. Domain Layer (`domain/voice/VoiceModels.kt`)
Enforces strict conversational states: `IDLE`, `LISTENING`, `PROCESSING`, `SPEAKING`, and `ERROR`.

### 2. Networking Layer (`network/AuraApiClient.kt`)
An isolated HTTP `Retrofit` client providing structured JSON bridging via `Gson` to the FastAPI backend's `/ai/converse` endpoint.

### 3. Speech Abstractions (`voice/`)
- `AuraSpeechRecognizer`: Wraps Android's internal STT. Broadcasts partial/final transcripts, controls hardware microphone capture, and maps low-level system errors to readable messages.
- `AuraTextToSpeech`: Wraps Android's internal TTS. Manages system resources, controls speech emission, and detects utterance completion.

### 4. ViewModel & UI (`ui/voice/`)
`VoiceViewModel` manages the State Machine. It converts microphone taps to `startListening()`, pushes transcribed text to `processTextWithBackend()`, and routes the AI string response to `speakResponse()`. 
`VoiceScreen` exposes a clear, responsive Compose UI mapped directly to `VoiceState`.

## Flow
1. **User Request**: Presses Microphone Button on `VoiceScreen`.
2. **STT Processing**: Native SpeechRecognizer runs, UI displays `"Listening..."` and partial transcripts.
3. **Network Call**: Transcribed text hits Retrofit via HTTP POST `/ai/converse`. UI displays `"Thinking..."`.
4. **Backend Pipeline**: Context Engine -> AI Orchestrator -> Gateway Execution -> Final Text.
5. **TTS Playback**: Text arrives at Android. `AuraTextToSpeech` speaks the response. UI displays `"Speaking..."`.
6. **Return to Idle**: Session terminates cleanly awaiting next manual interaction.

## Interruption
If the user taps the microphone while the system is speaking, the TTS is instantly flushed, and the system transitions directly into `LISTENING`.

## Offline Behavior
If the backend is offline or disconnected, `Retrofit` surfaces a network exception. The `VoiceViewModel` catches this and displays a human-readable `"AURA can't connect right now"` error rather than hallucinating an AI response.

## Security Constraints
- **NO API Keys**: The Android client holds no AI credentials.
- **Explicit Triggers**: Wake-words are explicitly forbidden at this phase. The microphone activates *only* on button press.
- **Restricted Permissions**: `RECORD_AUDIO` and `INTERNET` are explicitly requested and managed by Compose `rememberLauncherForActivityResult`.
