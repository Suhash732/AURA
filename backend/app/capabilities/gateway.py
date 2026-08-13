from typing import Dict, Any
import uuid
from app.capabilities.registry import registry
from app.capabilities.models import CapabilityResult
from app.capabilities.authorization import authorize
from app.capabilities.validation import validate_input
from app.capabilities.exceptions import (
    CapabilityError, CapabilityAuthorizationError, CapabilityValidationError, CapabilityExecutionError
)
import logging

logger = logging.getLogger(__name__)

class CapabilityGateway:
    def execute_capability(self, user_id: str, capability_id: str, arguments: Dict[str, Any]) -> CapabilityResult:
        logger.info(f"Gateway executing capability: {capability_id}")
        
        cap = registry.get(capability_id)
        if not cap:
            raise CapabilityValidationError(f"Unknown capability: {capability_id}")
            
        validate_input(cap.input_schema, arguments)
        authorize(user_id, cap)
        
        if cap.requires_confirmation:
            return CapabilityResult(
                status="confirmation_required", capability=cap.id,
                execution_id=str(uuid.uuid4()), reason="User confirmation required"
            )
            
        if cap.client_side:
            return CapabilityResult(
                status="client_execution_required", capability=cap.id,
                execution_id=str(uuid.uuid4())
            )
            
        executor, verifier = registry.get_handlers(cap.id)
        execution_id = str(uuid.uuid4())
        
        try:
            data = executor(arguments)
        except Exception as e:
            raise CapabilityExecutionError(f"Execution failed: {e}")
            
        try:
            verif = verifier(arguments, data)
        except Exception as e:
            verif = {"status": "VERIFICATION_ERROR", "error": str(e)}
            
        return CapabilityResult(
            status="success", capability=cap.id, execution_id=execution_id,
            data=data, verification=verif
        )
