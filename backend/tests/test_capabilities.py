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
        Capability(id="SECURE_OP", name="Secure", description="", permission="ADMIN", risk_level=RiskLevel.HIGH, input_schema={}, output_schema={}),
        lambda x: {}, lambda x,y: {}
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "SECURE_OP", {})

def test_capability_disabled():
    registry.register(
        Capability(id="DISABLED_OP", name="Disabled", description="", permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, input_schema={}, output_schema={}, enabled=False),
        lambda x: {}, lambda x,y: {}
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "DISABLED_OP", {})

def test_capability_requires_confirmation():
    registry.register(
        Capability(id="CONFIRM_OP", name="Confirm", description="", permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, input_schema={}, output_schema={}, requires_confirmation=True),
        lambda x: {}, lambda x,y: {}
    )
    res = gateway.execute_capability("u1", "CONFIRM_OP", {})
    assert res.status == "confirmation_required"

def test_capability_execution_success():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0})
    assert res.status == "success"
    assert res.verification["status"] == "VERIFIED"

def test_capability_verification_failure():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0, "force_verify_fail": True})
    assert res.verification["status"] == "VERIFICATION_FAILED"
