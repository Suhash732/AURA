import os
from dotenv import load_dotenv
load_dotenv()
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

print("Starting backend test...")
request_data = {
    "session_id": "test-session-123",
    "current_mood": "STRESSED",
    "support_mode": "LISTENING",
    "current_message": "I've had a stressful day at work and I feel overwhelmed.",
    "recent_messages": [],
    "active_situation": None,
    "session_duration_ms": 10000,
    "previous_follow_ups": False
}

try:
    response = client.post("/api/v1/emotional/converse", json=request_data)
    print(f"Status Code: {response.status_code}")
    print("Response JSON:")
    print(response.json())
except Exception as e:
    print(f"Error during request: {e}")

