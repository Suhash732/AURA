import os

base = "backend/app/capabilities/registry.py"

with open(base, "r") as f:
    content = f.read()

device_caps = """

# --- DEVICE CAPABILITIES (Client-Side) ---

def client_side_dummy_executor(args: dict) -> dict:
    return {}

def client_side_dummy_verifier(args: dict, result: dict) -> dict:
    return {"status": "SUCCESS"}

registry.register(Capability(
    id="DEVICE_CALENDAR_READ", name="Read Calendar", description="Reads calendar events for a specific time window.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "start_time": {"type": "string", "description": "ISO8601 start time"}, 
            "end_time": {"type": "string", "description": "ISO8601 end time"}
        }, 
        "required": ["start_time", "end_time"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_SEARCH", name="Search Calendar", description="Searches calendar events.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "query": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"},
            "limit": {"type": "integer"}
        }, 
        "required": []
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_CREATE", name="Create Calendar Event", description="Creates a new calendar event.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "title": {"type": "string"},
            "description": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"},
            "location": {"type": "string"},
            "timezone": {"type": "string"}
        }, 
        "required": ["title", "start_time", "end_time"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_UPDATE", name="Update Calendar Event", description="Updates an existing calendar event.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "event_id": {"type": "string"},
            "title": {"type": "string"},
            "description": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"}
        }, 
        "required": ["event_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_DELETE", name="Delete Calendar Event", description="Deletes a calendar event. Requires confirmation.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.HIGH, client_side=True, requires_confirmation=True,
    input_schema={
        "type": "object", 
        "properties": {
            "event_id": {"type": "string"}
        }, 
        "required": ["event_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONTACT_READ", name="Read Contact", description="Read a specific contact by ID.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "contact_id": {"type": "string"}
        }, 
        "required": ["contact_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONTACT_SEARCH", name="Search Contacts", description="Searches contacts by name, phone, or email.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "name": {"type": "string"},
            "phone": {"type": "string"},
            "email": {"type": "string"},
            "limit": {"type": "integer"}
        }, 
        "required": []
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_PHONE_DIAL", name="Dial Phone", description="Opens the phone dialer with a specific number. Does not automatically call.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "phone_number": {"type": "string"}
        }, 
        "required": ["phone_number"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)
"""

if "DEVICE_CALENDAR_READ" not in content:
    with open(base, "a") as f:
        f.write(device_caps)
    print("Added device caps to registry")
else:
    print("Already added")
