import json
import urllib.request
import time

req_data = {
    "session_id": "test-session",
    "current_mood": "neutral",
    "support_mode": "LISTENING",
    "current_message": "hello",
    "recent_messages": [],
    "session_duration_ms": 1000,
    "previous_follow_ups": False
}

req = urllib.request.Request(
    'http://127.0.0.1:8000/api/v1/emotional/converse',
    data=json.dumps(req_data).encode('utf-8'),
    headers={'Content-Type': 'application/json'}
)

try:
    with urllib.request.urlopen(req) as response:
        print(f"Status: {response.status}")
        print(response.read().decode('utf-8'))
except urllib.error.HTTPError as e:
    print(f"HTTPError: {e.code}")
    print(e.read().decode('utf-8'))
except Exception as e:
    print(f"Error: {e}")
