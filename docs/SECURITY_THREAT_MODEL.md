# AURA V1.0 - Security Threat Model

## 1. Trust Boundaries
* **Client Boundary (Android App)**: Untrusted. Can be compromised. Holds no direct database access, no API keys for LLM, and no orchestration logic.
* **Network Boundary**: Encrypted via TLS (except for local emulator testing). Requests are validated by API Gateway.
* **Server Boundary (FastAPI)**: Trusted. Handles validation, authorization, rate limiting, and coordination with LLM.
* **LLM Boundary**: Untrusted for structured logic. Outputs are strictly parsed and validated using Pydantic schemas. Tool calls are strictly authorized before execution.

## 2. Threat Actors
* **Malicious Users**: Attempting IDOR (Insecure Direct Object Reference) to access other users' memories, tasks, goals, or devices.
* **Compromised LLM / Prompt Injection**: Attempting to execute unauthorized capabilities or exfiltrate data.
* **Malicious Apps on Device**: Attempting to intercept intents, read notifications, or hijack PendingIntents.

## 3. Mitigations Implemented
* **IDOR Prevention**: All API routes inject `user_id` securely from the authorization context (`get_current_user_id`). The Orchestrator engine receives this identity directly.
* **Capability Gateway**: Execution of capabilities checks a strict permission allow-list (e.g., `READ_MEMORY`, `CREATE_TASK`).
* **Input Validation**: Hardened Pydantic schemas prevent unbounded string lengths (max 255/1000 characters), mitigating ReDoS and excessive memory consumption.
* **Request Limits**: 5MB hard limit on HTTP requests via middleware.
* **Rate Limiting**: IP-based rate limiting (200 requests/minute) for MVP brute-force protection.
* **Android PendingIntents**: All `PendingIntents` are flagged with `FLAG_IMMUTABLE`.
* **Exported Components**: Broadcast receivers and internal services are `exported="false"`.

## 4. Residual Risks
* **Production Authentication**: Currently relies on a mock provider or injected headers. A full OAuth2/OIDC implementation is required for true production deployment.
* **Secrets Management**: Local environment variables are used. A secure vault (e.g., AWS Secrets Manager, HashiCorp Vault) is required.
