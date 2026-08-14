from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse, OrchestrationState
from app.orchestrator.state import OrchestratorContext
from app.orchestrator.exceptions import OrchestratorLimitError
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.registry import registry
from app.capabilities.exceptions import CapabilityError, CapabilityAuthorizationError, CapabilityValidationError
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role, AIToolCall
from app.context.service import ContextEngineService
from app.core.database import SessionLocal
import logging
import json

logger = logging.getLogger(__name__)
MAX_TOOL_ITERATIONS = 5

# Global in-memory conversation store for mock purposes
CONVERSATIONS = {}

class AIOrchestrator:
    def __init__(self):
        self.provider = create_ai_provider()
        self.gateway = CapabilityGateway()
        
    async def converse(self, req: OrchestratorRequest, user_id: str) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        if req.conversation_id not in CONVERSATIONS:
            CONVERSATIONS[req.conversation_id] = []
        messages = CONVERSATIONS[req.conversation_id]
        
        # Build Context Engine System Prompt
        db = SessionLocal()
        try:
            context_svc = ContextEngineService(db)
            
            recent_msgs = []
            for m in messages:
                if m.role in (Role.USER, Role.ASSISTANT):
                    recent_msgs.append({"role": m.role.value, "content": m.content or ""})
                    
            device_context_raw = None
            if req.metadata and "device_context" in req.metadata:
                device_context_raw = req.metadata["device_context"]

            system_context_str = context_svc.build_context(
                user_id=user_id,
                query=req.message or "",
                recent_messages=recent_msgs,
                device_context_raw=device_context_raw
            )
        finally:
            db.close()
        
        if req.message:
            messages.append(AIMessage(role=Role.USER, content=req.message))
            
        if req.tool_results:
            for tr in req.tool_results:
                msg_content = json.dumps(tr.result)
                messages.append(AIMessage(role=Role.TOOL, tool_call_id=tr.tool_call_id, name=tr.name, content=msg_content))
        
        tools_executed = []
        
        for iteration in range(MAX_TOOL_ITERATIONS):
            ctx.transition_to(OrchestrationState.PLANNING)
            prompt_messages = [AIMessage(role=Role.SYSTEM, content=system_context_str)] + messages
            ai_req = AIRequest(messages=prompt_messages, tools=registry.list_capabilities())
            
            ai_res = await self.provider.generate(ai_req)
            
            if not ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.COMPLETED)
                messages.append(AIMessage(role=Role.ASSISTANT, content=ai_res.content))
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response=ai_res.content or "No response.",
                    tool_calls=tools_executed,
                    status="completed"
                )
                
            ctx.transition_to(OrchestrationState.AWAITING_TOOL)
            client_calls = []
            
            for tool_call in ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.VALIDATING)
                try:
                    ctx.transition_to(OrchestrationState.AUTHORIZING)
                    ctx.transition_to(OrchestrationState.EXECUTING)
                    
                    res = self.gateway.execute_capability(user_id, tool_call.name, tool_call.arguments)
                    
                    if res.status == "client_execution_required":
                        client_calls.append(tool_call)
                        tools_executed.append({
                            "id": tool_call.id,
                            "name": tool_call.name,
                            "arguments": tool_call.arguments,
                            "status": "client_execution_required"
                        })
                        continue
                        
                    ctx.transition_to(OrchestrationState.VERIFYING)
                    
                    msg_content = json.dumps(res.model_dump())
                    tools_executed.append({
                        "id": tool_call.id,
                        "name": tool_call.name,
                        "arguments": tool_call.arguments,
                        "result": res.model_dump()
                    })
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                    
                except CapabilityAuthorizationError as e:
                    ctx.transition_to(OrchestrationState.DENIED)
                    msg_content = json.dumps({"status": "denied", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                except CapabilityValidationError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                except CapabilityError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
            
            if client_calls:
                messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=client_calls))
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response="Pending client action.",
                    tool_calls=tools_executed,
                    status="client_action_required"
                )
                
        raise OrchestratorLimitError("Maximum tool iterations reached.")
