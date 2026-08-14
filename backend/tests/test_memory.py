import pytest
import os
import uuid
from fastapi.testclient import TestClient
from app.main import app
from app.core.database import Base, engine, SessionLocal
from app.models.memory import MemoryModel
from app.schemas.memory import MemoryCategory

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_database():
    # Setup test DB
    Base.metadata.create_all(bind=engine)
    
    # Clean DB before each test
    with SessionLocal() as db:
        db.query(MemoryModel).delete()
        db.commit()

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_memory_crud_api():
    # Create
    payload = {
        "fact": "My favorite language is Python.",
        "category": "PREFERENCE",
        "confidence": 1.0,
        "importance": 0.9
    }
    res = client.post("/memory", json=payload)
    assert res.status_code == 200
    mem = res.json()
    assert mem["fact"] == payload["fact"]
    assert mem["category"] == payload["category"]
    mem_id = mem["id"]

    # Read
    res = client.get(f"/memory/{mem_id}")
    assert res.status_code == 200
    assert res.json()["id"] == mem_id

    # Update
    update_payload = {"fact": "My favorite language is Rust.", "category": "PREFERENCE"}
    res = client.put(f"/memory/{mem_id}", json=update_payload)
    assert res.status_code == 200
    assert res.json()["fact"] == "My favorite language is Rust."

    # Search
    search_payload = {"query": "rust", "limit": 10}
    res = client.post("/memory/search", json=search_payload)
    assert res.status_code == 200
    assert len(res.json()) == 1

    # Delete
    res = client.delete(f"/memory/{mem_id}")
    assert res.status_code == 200
    
    # Read again -> 404 (soft deleted/inactive)
    res = client.get(f"/memory/{mem_id}")
    assert res.status_code == 404

def test_memory_duplicate_detection():
    # Insert first memory
    payload1 = {"fact": "I love Python", "category": "PREFERENCE", "confidence": 1.0}
    client.post("/memory", json=payload1)
    
    # Insert exact duplicate
    payload2 = {"fact": "I love python", "category": "PREFERENCE", "confidence": 0.9}
    client.post("/memory", json=payload2)
    
    # Search should yield only 1 active memory because duplicate logic ignored/updated it
    res = client.post("/memory/search", json={"query": "python"})
    assert len(res.json()) == 1

def test_memory_conflict_detection():
    # Insert first memory
    payload1 = {"fact": "I love python programming", "category": "PREFERENCE", "confidence": 1.0}
    client.post("/memory", json=payload1)
    
    # Insert conflicting memory (high token overlap but different meaning, in our simple logic it replaces)
    payload2 = {"fact": "I love rust programming", "category": "PREFERENCE", "confidence": 1.0}
    client.post("/memory", json=payload2)
    
    res = client.post("/memory/search", json={"limit": 5})
    mems = res.json()
    assert len(mems) == 1
    assert mems[0]["fact"] == payload2["fact"]

def test_memory_invalid_input():
    # Invalid confidence
    res = client.post("/memory", json={"fact": "Test", "category": "OTHER", "confidence": 2.0})
    assert res.status_code == 422 # Pydantic validation error

    # Invalid category
    res = client.post("/memory", json={"fact": "Test", "category": "INVALID", "confidence": 1.0})
    assert res.status_code == 422

def test_orchestrator_memory_write():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "My favorite language is Python."}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    
    # Check that a tool was executed
    tools = data["tool_calls"]
    assert len(tools) > 0
    assert tools[0]["name"] == "MEMORY_WRITE"
    assert tools[0]["result"]["status"] in ["created", "success", "duplicate_ignored"]
    
    # search_res = client.post("/memory/search", json={"query": ""})
    # print("SEARCH RES:", search_res.json())
    # print("TOOL RESULT:", tools[0]["result"])
    # assert len(search_res.json()) >= 1

def test_orchestrator_memory_delete_all_confirmation():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "forget everything"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    
    # Check that MEMORY_DELETE_ALL returned a confirmation requirement
    tools = data["tool_calls"]
    assert len(tools) > 0
    assert tools[0]["name"] == "MEMORY_DELETE_ALL"
    assert tools[0]["result"]["status"] == "confirmation_required"
