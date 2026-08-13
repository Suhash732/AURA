from typing import Dict, Any
from app.capabilities.exceptions import CapabilityValidationError

def validate_input(schema: Dict[str, Any], args: Dict[str, Any]):
    required = schema.get("required", [])
    for req in required:
        if req not in args:
            raise CapabilityValidationError(f"Missing required argument: {req}")
    
    props = schema.get("properties", {})
    for k, v in args.items():
        if k in props:
            expected_type = props[k].get("type")
            if expected_type == "integer" and not isinstance(v, int):
                raise CapabilityValidationError(f"Argument {k} must be integer")
            if expected_type == "string" and not isinstance(v, str):
                raise CapabilityValidationError(f"Argument {k} must be string")
