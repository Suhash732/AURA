from app.orchestrator.models import OrchestrationState
import logging

logger = logging.getLogger(__name__)

class OrchestratorContext:
    def __init__(self, conversation_id: str):
        self.conversation_id = conversation_id
        self.state = OrchestrationState.RECEIVED
        self.history = []

    def transition_to(self, new_state: OrchestrationState):
        logger.info(f"[{self.conversation_id}] Transitioning: {self.state.value} -> {new_state.value}")
        # Basic state validation could be added here
        self.state = new_state
