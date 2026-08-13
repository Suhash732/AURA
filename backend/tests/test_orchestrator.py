import pytest
import os
from fastapi.testclient import TestClient
from app.main import app
from app.orchestrator.registry import registry, ToolDefinition

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_health():
    res = client.get("/health")
    assert res.status_code == 200

def test_ai_test_endpoint():
    res = client.post("/ai/test", json={"messages": [{"role": "user", "content": "Hello AURA"}]})
    assert res.status_code == 200

def test_converse_normal():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Hello AURA"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert len(data["tool_calls"]) == 0

def test_converse_tool_alarm():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 1
    assert data["tool_calls"][0]["name"] == "mock_set_alarm"
    assert data["tool_calls"][0]["result"]["execution_status"] == "success"
    assert data["tool_calls"][0]["result"]["verification_status"] == "verified"

def test_converse_tool_invalid_args():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 0
    assert "fail" in data["response"].lower()

def test_converse_unknown_tool():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert "fail" in data["response"].lower()

def test_authorization_denial():
    # Register a tool that needs admin
    registry.register(
        ToolDefinition(name="mock_admin", description="test", schema={"type": "object", "properties": {}}, capability="SUPER_ADMIN"),
        lambda x: {}
    )
    # Actually we can't easily trigger this via the mock AI provider without updating it.
    # We will test execution layer directly.
    from app.orchestrator.execution import execute_tool
    from app.orchestrator.exceptions import AuthorizationError
    with pytest.raises(AuthorizationError):
        execute_tool("u1", "mock_admin", {})
