import pytest
from fastapi.testclient import TestClient
from app.main import app
from app.api.dependencies import get_current_user_id

client = TestClient(app)

def test_request_size_limit():
    # Attempt to send a request larger than 5MB
    large_payload = "A" * (6 * 1024 * 1024)
    # The middleware should reject this
    response = client.post("/ai/converse", data=large_payload, headers={"Content-Length": str(len(large_payload))})
    assert response.status_code == 413
    assert response.json()["error"] == "request_too_large"

def test_pydantic_string_length_limit():
    # Attempt to create a task with a title larger than 255 chars
    long_title = "A" * 300
    app.dependency_overrides[get_current_user_id] = lambda: "test_user"
    response = client.post("/tasks", json={"title": long_title})
    assert response.status_code == 422 # Unprocessable Entity (Validation Error)
    del app.dependency_overrides[get_current_user_id]

def test_unknown_capability_rejection():
    # Try to execute an unknown capability via capability gateway
    from app.capabilities.gateway import CapabilityGateway
    from app.capabilities.exceptions import CapabilityError
    gateway = CapabilityGateway()
    with pytest.raises(CapabilityError, match="Unknown capability"):
        gateway.execute_capability("test_user", "UNKNOWN_CAPABILITY_XYZ", {})

def test_unauthorized_capability_rejection():
    # Add a mock capability to the registry that requires a permission not in allowed_permissions
    from app.capabilities.registry import registry
    from app.capabilities.models import Capability
    from app.capabilities.gateway import CapabilityGateway
    from app.capabilities.exceptions import CapabilityAuthorizationError
    
    from app.capabilities.models import RiskLevel
    cap = Capability(
        id="DANGEROUS_OP",
        name="Dangerous Op",
        description="Dangerous",
        permission="DANGEROUS_PERMISSION_NOT_ALLOWED",
        input_schema={"type": "object"},
        output_schema={"type": "object"},
        risk_level=RiskLevel.HIGH
    )
    # We directly inject it into the registry for testing
    registry._capabilities["DANGEROUS_OP"] = cap
    registry._handlers["DANGEROUS_OP"] = (lambda args: {}, lambda args, res: {})
    
    gateway = CapabilityGateway()
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("test_user", "DANGEROUS_OP", {})
        
    # Cleanup
    del registry._capabilities["DANGEROUS_OP"]
    del registry._handlers["DANGEROUS_OP"]
