# AURA AI

AURA AI is an Android-first, hybrid offline/online personal AI voice assistant and companion.

## Project Vision
AURA operates strictly under an UNDERSTAND -> AUTHORIZE -> EXECUTE -> VERIFY -> REPORT lifecycle, 
ensuring the user's intent is carried out precisely while maintaining strong privacy and security.

## Major Systems (Planned)
1. Voice & Conversation System
2. Personal Memory System
3. Context Engine
4. AI Orchestrator
5. Android Action System
6. Intelligent Event Automation
7. Tasks & Reminder System
8. Goals & Planning System
9. AI Companion System
10. Supported App Integration
11. Smart Notification System
12. Privacy & Permission System

## Technology Stack
- **Android Client**: Kotlin, Jetpack Compose, Android Architecture Components, Room, Coroutines/Flow.
- **Backend API**: Python 3.12, FastAPI, Pydantic, SQLAlchemy.
- **Database**: PostgreSQL (Server), Room/SQLite (Android Local).
- **AI Abstraction**: Provider-Agnostic Adapter Pattern.

## Project Structure
- `android/`: Native Android application.
- `backend/`: Python FastAPI backend.
- `docs/`: Architecture and development documentation.
- `scripts/`: Utility scripts.
- `tests/`: End-to-End tests and integration tests.

## Development & Security Philosophy
- **Modular and Testable**: Clear separation of concerns (Clean Architecture on Android, Routers/Services on backend).
- **Security**: No secrets checked into source control. API keys and sensitive tokens are strictly managed.
- **Privacy**: Granular permissions, local-first processing where practical, and explicit consent for external integrations.

**Current Development Stage:** FOUNDATION (Stage 3). No AI, Voice, or major features are implemented yet.
