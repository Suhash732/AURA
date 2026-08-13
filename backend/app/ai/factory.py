import os
from app.ai.provider import AIProvider
from app.ai.providers.mock import MockAIProvider
from app.ai.exceptions import AIConfigurationError

def create_ai_provider() -> AIProvider:
    provider_name = os.getenv("AI_PROVIDER", "mock").lower()
    
    if provider_name == "mock":
        return MockAIProvider()
    
    # Future providers will be registered here.
    raise AIConfigurationError(f"Unknown AI Provider: {provider_name}")
