from app.orchestrator.exceptions import AuthorizationError

def authorize_capability(user_id: str, capability: str) -> bool:
    # Mock capability policy
    if capability in ["EXECUTE_ALARM", "WRITE_TASK", "WRITE_MEMORY"]:
        return True
    return False
