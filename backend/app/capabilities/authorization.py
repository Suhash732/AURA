from app.capabilities.models import Capability
from app.capabilities.exceptions import CapabilityAuthorizationError

def authorize(user_id: str, cap: Capability) -> bool:
    if not cap.enabled:
        raise CapabilityAuthorizationError(f"Capability {cap.id} is disabled.")
        
    if cap.permission in ["EXECUTE_ALARM", "WRITE_TASK", "WRITE_MEMORY"]:
        return True
    
    raise CapabilityAuthorizationError(f"Permission {cap.permission} denied for {cap.id}.")
