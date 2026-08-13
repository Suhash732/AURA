class AIProviderError(Exception):
    pass

class AIAuthenticationError(AIProviderError):
    pass

class AIConfigurationError(AIProviderError):
    pass

class AIRateLimitError(AIProviderError):
    pass

class AITimeoutError(AIProviderError):
    pass

class AIResponseError(AIProviderError):
    pass
