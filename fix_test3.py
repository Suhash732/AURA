import os

base_registry = "backend/app/capabilities/registry.py"
with open(base_registry, "r") as f:
    content = f.read()
content = content.replace('permission=None', 'permission="DEVICE_ACCESS"')
with open(base_registry, "w") as f:
    f.write(content)

base_test = "backend/tests/test_device_capabilities.py"
with open(base_test, "r") as f:
    content = f.read()

mock_auth = """
from unittest.mock import patch

@patch('app.capabilities.gateway.authorize')
def test_client_side_returns_client_execution_required(mock_auth):
    mock_auth.return_value = None
    gw = CapabilityGateway()
    res = gw.execute_capability("test_user", "DEVICE_PHONE_DIAL", {"phone_number": "12345"})
    assert res.status == "client_execution_required"

@patch('app.capabilities.gateway.authorize')
def test_invalid_arguments_rejected(mock_auth):
    mock_auth.return_value = None
    gw = CapabilityGateway()
    with pytest.raises(CapabilityValidationError):
        # Missing required phone_number
        gw.execute_capability("test_user", "DEVICE_PHONE_DIAL", {})
"""
# Replace the last two tests
content = content[:content.find("def test_client_side_returns_client_execution_required")]
content += mock_auth.strip() + "\n"
with open(base_test, "w") as f:
    f.write(content)

print("Fixed mock tests")
