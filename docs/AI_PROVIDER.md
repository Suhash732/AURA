# AI Provider Abstraction Layer

This module defines the strictly isolated, provider-agnostic interface for AURA AI to communicate with LLMs.

## Purpose
The AI Provider is responsible exclusively for generating responses based on structured prompts. It is **NOT** the orchestrator and has **NO** access to execute Android actions, database queries, or automations directly. 

## Models
- **AIMessage**: Represents a single conversation turn (Role + Content).
- **AIRequest**: A structured payload containing messages and generation settings (model, temperature).
- **AIResponse**: A normalized response object guaranteeing consistent schema regardless of the underlying LLM provider.

## Provider Factory
Providers are instantiated via `create_ai_provider()` which reads the `AI_PROVIDER` environment variable.

## Mock Provider
A `MockAIProvider` is implemented by default. It provides a deterministic response (`"Mock AI response."`) and avoids network calls/costs, enabling rapid offline testing.

## Endpoint
A temporary `POST /ai/test` endpoint exposes the abstraction for testing. This is purely infrastructural and will be superseded by the full Orchestrator endpoint in future stages.

## Security
API keys must remain server-side and are NEVER sent to the Android application.
