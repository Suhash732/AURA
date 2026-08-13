import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(root_dir)

# 1. Create requirements-dev.txt
with open("requirements-dev.txt", "w") as f:
    f.write("pytest>=8.0.0\nhttpx>=0.27.0\n")

# 2. Setup AI module structure
os.makedirs("app/ai/providers", exist_ok=True)
os.makedirs("app/api/routers", exist_ok=True)

with open("app/ai/__init__.py", "w") as f:
    f.write("")
with open("app/ai/providers/__init__.py", "w") as f:
    f.write("")
with open("app/api/routers/__init__.py", "w") as f:
    f.write("")

# 3. Models
with open("app/ai/models.py", "w") as f:
    f.write("""from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict

class Role(str, Enum):
    SYSTEM = "system"
    USER = "user"
    ASSISTANT = "assistant"

class AIMessage(BaseModel):
    role: Role
    content: str
    
class AIRequest(BaseModel):
    messages: List[AIMessage]
    model: Optional[str] = None
    temperature: Optional[float] = None
    max_tokens: Optional[int] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class AIResponse(BaseModel):
    content: str
    provider: str
    model: str
    finish_reason: str = "stop"
    usage: Optional[Dict[str, int]] = Field(default_factory=dict)
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
""")

# 4. Exceptions
with open("app/ai/exceptions.py", "w") as f:
    f.write("""class AIProviderError(Exception):
    pass

class AIAuthenticationError(AIProviderError):
    pass

class AIConfigurationError(AIProviderError):
    pass

class AIRateLimitError(AIProviderError):
    pass

class AITimeoutError(AIProviderError):
    pass

class AIResponseError(AIProviderError):
    pass
""")

# 5. Abstract Provider
with open("app/ai/provider.py", "w") as f:
    f.write("""from abc import ABC, abstractmethod
from app.ai.models import AIRequest, AIResponse

class AIProvider(ABC):
    @abstractmethod
    async def generate(self, request: AIRequest) -> AIResponse:
        pass
""")

# 6. Mock Provider
with open("app/ai/providers/mock.py", "w") as f:
    f.write("""from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse

class MockAIProvider(AIProvider):
    async def generate(self, request: AIRequest) -> AIResponse:
        return AIResponse(
            content="Mock AI response.",
            provider="mock",
            model="mock-model",
            finish_reason="stop",
            usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
        )
""")

# 7. Factory
with open("app/ai/factory.py", "w") as f:
    f.write("""import os
from app.ai.provider import AIProvider
from app.ai.providers.mock import MockAIProvider
from app.ai.exceptions import AIConfigurationError

def create_ai_provider() -> AIProvider:
    provider_name = os.getenv("AI_PROVIDER", "mock").lower()
    
    if provider_name == "mock":
        return MockAIProvider()
    
    # Future providers will be registered here.
    raise AIConfigurationError(f"Unknown AI Provider: {provider_name}")
""")

# 8. API Router
with open("app/api/routers/ai.py", "w") as f:
    f.write("""from fastapi import APIRouter, HTTPException
from app.ai.models import AIRequest, AIResponse
from app.ai.factory import create_ai_provider
from app.ai.exceptions import AIProviderError

router = APIRouter(prefix="/ai", tags=["AI"])

@router.post("/test", response_model=AIResponse)
async def test_ai_provider(request: AIRequest):
    \"\"\"
    Minimal development endpoint to test the AI provider abstraction.
    THIS IS NOT THE FINAL AI ORCHESTRATOR.
    \"\"\"
    try:
        provider = create_ai_provider()
        response = await provider.generate(request)
        return response
    except AIProviderError as e:
        raise HTTPException(status_code=500, detail=str(e))
""")

# 9. Update main.py
with open("app/main.py", "w") as f:
    f.write("""from fastapi import FastAPI
from pydantic import BaseModel
from app.api.routers import ai

app = FastAPI(title="AURA AI Backend", version="1.0.0")
app.include_router(ai.router)

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
""")

# 10. Tests
with open("tests/test_ai_provider.py", "w") as f:
    f.write("""import pytest
import os
from fastapi.testclient import TestClient
from app.main import app
from app.ai.models import AIMessage, AIRequest, Role
from app.ai.factory import create_ai_provider
from app.ai.providers.mock import MockAIProvider
from app.ai.exceptions import AIConfigurationError

client = TestClient(app)

def test_aimessage_validation():
    msg = AIMessage(role=Role.USER, content="Hello")
    assert msg.role == "user"
    assert msg.content == "Hello"

def test_airequest_validation():
    req = AIRequest(messages=[AIMessage(role=Role.USER, content="Hello")])
    assert len(req.messages) == 1
    assert req.model is None

def test_mock_provider_generation():
    import asyncio
    provider = MockAIProvider()
    req = AIRequest(messages=[AIMessage(role=Role.USER, content="Test")])
    response = asyncio.run(provider.generate(req))
    assert response.content == "Mock AI response."
    assert response.provider == "mock"

def test_provider_factory_mock():
    os.environ["AI_PROVIDER"] = "mock"
    provider = create_ai_provider()
    assert isinstance(provider, MockAIProvider)

def test_provider_factory_invalid():
    os.environ["AI_PROVIDER"] = "invalid"
    with pytest.raises(AIConfigurationError):
        create_ai_provider()

def test_ai_test_endpoint():
    os.environ["AI_PROVIDER"] = "mock"
    payload = {
        "messages": [
            {"role": "user", "content": "Hello AURA"}
        ]
    }
    response = client.post("/ai/test", json=payload)
    assert response.status_code == 200
    data = response.json()
    assert data["content"] == "Mock AI response."
    assert data["provider"] == "mock"
""")

# 11. Docs
os.chdir("..") # back to root
os.makedirs("docs", exist_ok=True)
with open("docs/AI_PROVIDER.md", "w") as f:
    f.write("""# AI Provider Abstraction Layer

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
""")

with open(".env.example", "w") as f:
    f.write("""AI_PROVIDER=mock
AI_MODEL=
AI_API_KEY=
DATABASE_URL=postgresql://user:password@localhost:5432/aura_db
SECRET_KEY=replace_this_with_a_secure_random_key
""")

print("AI Provider files successfully created.")
