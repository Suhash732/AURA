from fastapi import APIRouter, HTTPException
from app.ai.models import AIRequest, AIResponse
from app.ai.factory import create_ai_provider
from app.ai.exceptions import AIProviderError

router = APIRouter(prefix="/ai", tags=["AI"])

@router.post("/test", response_model=AIResponse)
async def test_ai_provider(request: AIRequest):
    """
    Minimal development endpoint to test the AI provider abstraction.
    THIS IS NOT THE FINAL AI ORCHESTRATOR.
    """
    try:
        provider = create_ai_provider()
        response = await provider.generate(request)
        return response
    except AIProviderError as e:
        raise HTTPException(status_code=500, detail=str(e))
