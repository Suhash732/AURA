from pydantic_settings import BaseSettings

class Settings(BaseSettings):
    CONTEXT_MAX_MESSAGES: int = 10
    CONTEXT_MAX_MEMORY_ITEMS: int = 5
    CONTEXT_MAX_TASK_ITEMS: int = 5
    CONTEXT_MAX_GOAL_ITEMS: int = 5
    CONTEXT_MAX_CHARACTERS: int = 4000
    CONTEXT_MIN_RELEVANCE: float = 0.4
    
    # Relevance tuning weights
    WEIGHT_KEYWORD: float = 0.5
    WEIGHT_IMPORTANCE: float = 0.2
    WEIGHT_CONFIDENCE: float = 0.2
    WEIGHT_RECENCY: float = 0.1

settings = Settings()
