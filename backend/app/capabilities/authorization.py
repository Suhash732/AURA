from app.capabilities.models import Capability
from app.capabilities.exceptions import CapabilityAuthorizationError

def authorize(user_id: str, cap: Capability) -> bool:
    if not cap.enabled:
        raise CapabilityAuthorizationError(f"Capability {cap.id} is disabled.")
        
    allowed_permissions = [
        "EXECUTE_ALARM", 
        "READ_TASK", "WRITE_TASK", "UPDATE_TASK", "DELETE_TASK", "COMPLETE_TASK",
        "READ_GOAL", "WRITE_GOAL", "UPDATE_GOAL", "DELETE_GOAL", "COMPLETE_GOAL",
        "READ_MEMORY", "WRITE_MEMORY", "UPDATE_MEMORY", "DELETE_MEMORY", "DELETE_ALL_MEMORY",
        "READ_AUTOMATION", "WRITE_AUTOMATION", "UPDATE_AUTOMATION", "DELETE_AUTOMATION", "ENABLE_AUTOMATION", "DISABLE_AUTOMATION",
        "READ_NOTIFICATION", "WRITE_NOTIFICATION", "MARK_READ_NOTIFICATION", "DISMISS_NOTIFICATION", "CANCEL_NOTIFICATION", "DELETE_ALL_NOTIFICATION",
        "DEVICE_ACCESS"
    ]
    
    if cap.permission in allowed_permissions:
        return True
    
    raise CapabilityAuthorizationError(f"Permission {cap.permission} denied for {cap.id}.")
