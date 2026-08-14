from fastapi import APIRouter, HTTPException, Depends
from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse
from app.orchestrator.orchestrator import AIOrchestrator
from app.orchestrator.exceptions import OrchestratorLimitError
from app.api.dependencies import get_current_user_id
import logging

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/ai", tags=["Orchestrator"])
orchestrator_instance = AIOrchestrator()

@router.post("/converse", response_model=OrchestratorResponse)
async def converse(request: OrchestratorRequest, user_id: str = Depends(get_current_user_id)):
    try:
        logger.info("orchestration_started")
        response = await orchestrator_instance.converse(request, user_id)
        logger.info("orchestration_completed")
        return response
    except OrchestratorLimitError as e:
        logger.error(f"orchestration_failed: {e}")
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        logger.error(f"orchestration_failed: {e}")
        raise HTTPException(status_code=500, detail="Internal Orchestrator Error")
