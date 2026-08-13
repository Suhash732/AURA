import pytest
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
