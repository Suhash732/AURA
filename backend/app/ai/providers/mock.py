from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse

class MockAIProvider(AIProvider):
    async def generate(self, request: AIRequest) -> AIResponse:
        return AIResponse(
            content="Mock AI response.",
            provider="mock",
            model="mock-model",
            finish_reason="stop",
            usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
        )
