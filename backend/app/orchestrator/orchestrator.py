from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse, OrchestrationState
from app.orchestrator.state import OrchestratorContext
from app.orchestrator.registry import registry
from app.orchestrator.execution import execute_tool
from app.orchestrator.exceptions import ValidationError, AuthorizationError, ToolExecutionError, OrchestratorLimitError
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role
import logging
import json

logger = logging.getLogger(__name__)
MAX_TOOL_ITERATIONS = 5

class AIOrchestrator:
    def __init__(self):
        self.provider = create_ai_provider()
        
    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        messages = [AIMessage(role=Role.USER, content=req.message)]
        tools_executed = []
        
        for iteration in range(MAX_TOOL_ITERATIONS):
            ctx.transition_to(OrchestrationState.PLANNING)
            ai_req = AIRequest(messages=messages, tools=registry.list_tools())
            
            ai_res = await self.provider.generate(ai_req)
            
            if not ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.COMPLETED)
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response=ai_res.content or "No response.",
                    tool_calls=tools_executed,
                    status="completed"
                )
                
            ctx.transition_to(OrchestrationState.AWAITING_TOOL)
            
            for tool_call in ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.VALIDATING)
                try:
                    ctx.transition_to(OrchestrationState.AUTHORIZING)
                    ctx.transition_to(OrchestrationState.EXECUTING)
                    
                    res = execute_tool(req.user_id, tool_call.name, tool_call.arguments)
                    
                    ctx.transition_to(OrchestrationState.VERIFYING)
                    
                    msg_content = json.dumps(res.dict())
                    tools_executed.append({
                        "name": tool_call.name,
                        "arguments": tool_call.arguments,
                        "result": res.dict()
                    })
                    
                except AuthorizationError as e:
                    ctx.transition_to(OrchestrationState.DENIED)
                    msg_content = json.dumps({"status": "denied", "error": str(e)})
                except ValidationError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                except ToolExecutionError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    
                # Add tool call and tool result to history
                messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                
        # Limit reached
        raise OrchestratorLimitError("Maximum tool iterations reached.")
