import os

with open(r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend\app\orchestrator\orchestrator.py", "r") as f:
    content = f.read()

# Add imports
if "from app.context.service import ContextEngineService" not in content:
    content = content.replace("from app.ai.models import AIRequest, AIMessage, Role, AIToolCall", 
                              "from app.ai.models import AIRequest, AIMessage, Role, AIToolCall\nfrom app.context.service import ContextEngineService\nfrom app.core.database import SessionLocal")

# Modify converse method
old_converse_start = """    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        if req.conversation_id not in CONVERSATIONS:
            CONVERSATIONS[req.conversation_id] = []
        messages = CONVERSATIONS[req.conversation_id]
        
        if req.message:
            messages.append(AIMessage(role=Role.USER, content=req.message))"""

new_converse_start = """    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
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
                    
            system_context_str = context_svc.build_context(
                user_id=req.user_id,
                query=req.message or "",
                recent_messages=recent_msgs
            )
        finally:
            db.close()
        
        if req.message:
            messages.append(AIMessage(role=Role.USER, content=req.message))"""

content = content.replace(old_converse_start, new_converse_start)

# Inject SYSTEM message before provider.generate
old_ai_req = """            ai_req = AIRequest(messages=messages, tools=registry.list_capabilities())
            
            ai_res = await self.provider.generate(ai_req)"""

new_ai_req = """            prompt_messages = [AIMessage(role=Role.SYSTEM, content=system_context_str)] + messages
            ai_req = AIRequest(messages=prompt_messages, tools=registry.list_capabilities())
            
            ai_res = await self.provider.generate(ai_req)"""

content = content.replace(old_ai_req, new_ai_req)

with open(r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend\app\orchestrator\orchestrator.py", "w") as f:
    f.write(content)

print("Orchestrator updated successfully.")
