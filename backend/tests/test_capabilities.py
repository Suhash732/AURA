import pytest
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.exceptions import CapabilityValidationError, CapabilityAuthorizationError
from app.capabilities.models import Capability, RiskLevel
from app.capabilities.registry import registry

gateway = CapabilityGateway()

def test_capability_lookup_success():
    assert registry.exists("ANDROID_ALARM_CREATE")

def test_capability_lookup_unknown():
    assert not registry.exists("UNKNOWN_CAP")
    with pytest.raises(CapabilityValidationError):
        gateway.execute_capability("u1", "UNKNOWN_CAP", {})

def test_capability_invalid_input():
    with pytest.raises(CapabilityValidationError):
        gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": "invalid"})

def test_capability_authorization_denied():
    registry.register(
        Capability(id="SECURE_OP", name="Secure", description="", permission="ADMIN", risk_level=RiskLevel.HIGH, input_schema={}, output_schema={})
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "SECURE_OP", {})

def test_capability_client_side():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0})
    assert res.status == "client_execution_required"
