from app.capabilities.models import Capability
from app.capabilities.exceptions import CapabilityAuthorizationError

def authorize(user_id: str, cap: Capability) -> bool:
    if not cap.enabled:
        raise CapabilityAuthorizationError(f"Capability {cap.id} is disabled.")
        
    allowed_permissions = [
        "EXECUTE_ALARM", "WRITE_TASK", 
        "READ_MEMORY", "WRITE_MEMORY", "UPDATE_MEMORY", "DELETE_MEMORY", "DELETE_ALL_MEMORY"
    ]
    
    if cap.permission in allowed_permissions:
        return True
    
    raise CapabilityAuthorizationError(f"Permission {cap.permission} denied for {cap.id}.")
