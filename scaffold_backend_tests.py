import os

base = "backend/tests/test_device_capabilities.py"
os.makedirs(os.path.dirname(base), exist_ok=True)

with open(base, "w", encoding="utf-8") as f:
    f.write("""
import pytest
from app.capabilities.registry import registry
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.exceptions import CapabilityValidationError

def test_device_capabilities_registered():
    caps = ["DEVICE_CALENDAR_READ", "DEVICE_CALENDAR_SEARCH", "DEVICE_CALENDAR_CREATE", 
            "DEVICE_CALENDAR_UPDATE", "DEVICE_CALENDAR_DELETE", "DEVICE_CONTACT_READ", 
            "DEVICE_CONTACT_SEARCH", "DEVICE_PHONE_DIAL"]
    
    for cap_id in caps:
        cap = registry.get(cap_id)
        assert cap is not None, f"{cap_id} should be registered"
        assert cap.client_side is True, f"{cap_id} should be client-side"

def test_device_calendar_delete_requires_confirmation():
    cap = registry.get("DEVICE_CALENDAR_DELETE")
    assert cap.requires_confirmation is True

def test_device_phone_dial_does_not_require_confirmation():
    cap = registry.get("DEVICE_PHONE_DIAL")
    assert cap.requires_confirmation is False

def test_client_side_returns_client_execution_required():
    gw = CapabilityGateway()
    res = gw.execute_capability("test_user", "DEVICE_PHONE_DIAL", {"phone_number": "12345"})
    assert res.status == "client_execution_required"

def test_invalid_arguments_rejected():
    gw = CapabilityGateway()
    with pytest.raises(CapabilityValidationError):
        # Missing required phone_number
        gw.execute_capability("test_user", "DEVICE_PHONE_DIAL", {})
""")
print("Created backend tests")
