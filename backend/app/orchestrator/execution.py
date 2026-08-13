from app.orchestrator.registry import registry
from app.orchestrator.authorization import authorize_capability
from app.orchestrator.exceptions import ValidationError, AuthorizationError, ToolExecutionError
from app.orchestrator.models import ToolExecutionResult
from typing import Dict, Any
import logging

logger = logging.getLogger(__name__)

def validate_arguments(schema: Dict[str, Any], args: Dict[str, Any]):
    # Basic schema validation (mock implementation of jsonschema)
    required = schema.get("required", [])
    for req in required:
        if req not in args:
            raise ValidationError(f"Missing required argument: {req}")
    
    props = schema.get("properties", {})
    for k, v in args.items():
        if k in props:
            expected_type = props[k].get("type")
            if expected_type == "integer" and not isinstance(v, int):
                raise ValidationError(f"Argument {k} must be integer")
            if expected_type == "string" and not isinstance(v, str):
                raise ValidationError(f"Argument {k} must be string")

def execute_tool(user_id: str, tool_name: str, arguments: Dict[str, Any]) -> ToolExecutionResult:
    logger.info(f"Executing tool: {tool_name}")
    tool_def = registry.get_definition(tool_name)
    if not tool_def:
        raise ValidationError(f"Unknown tool: {tool_name}")
        
    validate_arguments(tool_def.schema, arguments)
    
    if not authorize_capability(user_id, tool_def.capability):
        raise AuthorizationError(f"Capability {tool_def.capability} is not authorized.")
        
    executor = registry.get_executor(tool_name)
    try:
        res = executor(arguments)
        # Mock verification
        if arguments.get("force_verify_fail"):
            return ToolExecutionResult(execution_status="success", verification_status="failed", result_data=res)
        return ToolExecutionResult(execution_status="success", verification_status="verified", result_data=res)
    except Exception as e:
        raise ToolExecutionError(str(e))
