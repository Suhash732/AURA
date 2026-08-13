import pytest
import os
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_converse_tool_alarm():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 1
    assert data["tool_calls"][0]["name"] == "ANDROID_ALARM_CREATE"
    assert data["tool_calls"][0]["result"]["status"] == "success"

def test_converse_tool_invalid_args():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 0
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()

def test_converse_unknown_tool():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()
