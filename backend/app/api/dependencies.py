from fastapi import Request

def get_current_user_id(request: Request) -> str:
    """
    Centralized dependency for getting the current authenticated user's ID.
    For Milestone 20 development, this returns 'demo-user'.
    In production, this must validate a JWT or session token from the request headers.
    """
    # TODO: Implement actual JWT validation
    return "demo-user"
