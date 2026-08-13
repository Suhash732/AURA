import pytest
import os
import uuid
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_converse_tool_alarm_client_protocol():
    c_id = str(uuid.uuid4())
    # Step 1: User asks for alarm
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "client_action_required"
    assert len(data["tool_calls"]) == 1
    
    tcall = data["tool_calls"][0]
    assert tcall["name"] == "ANDROID_ALARM_CREATE"
    assert tcall["status"] == "client_execution_required"
    
    # Step 2: Client returns execution result
    payload2 = {
        "user_id": "u1", "conversation_id": c_id,
        "tool_results": [{
            "tool_call_id": tcall["id"],
            "name": tcall["name"],
            "result": {"status": "success", "verification_status": "verified"}
        }]
    }
    res2 = client.post("/ai/converse", json=payload2)
    assert res2.status_code == 200
    data2 = res2.json()
    assert data2["status"] == "completed"
    assert "success" in data2["response"].lower()

def test_converse_tool_invalid_args():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()

def test_converse_unknown_tool():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()
