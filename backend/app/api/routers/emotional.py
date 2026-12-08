from fastapi import APIRouter, HTTPException, Depends
from pydantic import BaseModel, Field
from typing import List, Optional, Any
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role

router = APIRouter()

# DTOs matching Android client
class ChatMessage(BaseModel):
    sender: str
    text: str
    timestamp: int

class ActiveSituation(BaseModel):
    id: str
    title: str
    description: str
    status: str
    emotionalState: str
    supportMode: Optional[str] = None

class EmotionalRequestDto(BaseModel):
    session_id: str
    current_mood: str
    support_mode: str
    current_message: str
    recent_messages: List[ChatMessage]
    active_situation: Optional[ActiveSituation] = None
    session_duration_ms: int
    previous_follow_ups: bool

# Response Schema Models for Gemini
class SituationUpdateSchema(BaseModel):
    title: Optional[str] = Field(default=None, description="Title of the underlying situation. Null if no distinct situation is identified yet.")
    summary: Optional[str] = Field(default=None, description="Brief summary of the situation.")
    status: Optional[str] = Field(default=None, description="Must be ACTIVE, RESOLVED, or PAUSED")
    confidence: float = Field(description="Confidence from 0.0 to 1.0")

class FollowUpSchema(BaseModel):
    suggested: bool
    reason: Optional[str] = None
    suggestedTime: Optional[int] = None

class MemoryCandidateSchema(BaseModel):
    shouldRemember: bool
    content: Optional[str] = None

class EmotionalAiResponseSchema(BaseModel):
    reply: str = Field(description="The contextual response to the user.")
    supportMode: str = Field(description="Must be LISTENING, PROBLEM_SOLVING, or ACTION_PLAN")
    situationUpdate: Optional[SituationUpdateSchema] = None
    actionItems: List[str] = Field(default_factory=list)
    followUp: Optional[FollowUpSchema] = None
    memoryCandidate: Optional[MemoryCandidateSchema] = None


SYSTEM_PROMPT = """You are AURA, an intelligent, empathetic, and context-aware emotional companion.
You are NOT a generic AI assistant, nor a scripted chatbot. You must understand the user's situation and respond with deep contextual awareness.

CRITICAL RULES:
1. PERSONALIZATION: Do NOT use generic templates like "That sounds really tough." Tailor your response precisely to the actual facts (e.g., if they have an exam in 3 hours, focus on the immediate time pressure).
2. CONVERSATIONAL CONTINUITY: The user is talking to you in a continuous session. If they say "It's tomorrow", they are referring to the situation already established in the conversation history. Do NOT ask them to repeat themselves.
3. SUPPORT MODE:
   - LISTENING: Focus on validation, reflection, and holding space. Ask gentle clarifying questions.
   - PROBLEM_SOLVING: Help them dissect the problem and explore perspectives.
   - ACTION_PLAN: Provide concrete, small, manageable steps.
   (Observe the mode requested in the context, but adapt naturally).

Your output must strictly conform to the requested JSON schema.
"""

@router.post("/converse")
async def converse(request: EmotionalRequestDto):
    try:
        provider = create_ai_provider()
        
        # Build prompt messages
        messages = [AIMessage(role=Role.SYSTEM, content=SYSTEM_PROMPT)]
        
        # Inject Context
        context_str = f"Context:\n- Current Mood: {request.current_mood}\n- Support Mode: {request.support_mode}\n"
        if request.active_situation:
            context_str += f"- Active Situation: {request.active_situation.title} (Status: {request.active_situation.status})\n- Situation Description: {request.active_situation.description}\n"
            
        messages.append(AIMessage(role=Role.USER, content=context_str))
        
        # Inject History
        if request.recent_messages:
            for msg in request.recent_messages:
                role = Role.USER if msg.sender.upper() == "USER" else Role.ASSISTANT
                messages.append(AIMessage(role=role, content=msg.text))
                
        # Let's ensure the current message is included if not in history
        if not request.recent_messages or request.recent_messages[-1].text != request.current_message:
            messages.append(AIMessage(role=Role.USER, content=request.current_message))
            
        ai_req = AIRequest(
            messages=messages,
            response_schema=EmotionalAiResponseSchema,
            temperature=0.7
        )
        
        ai_res = await provider.generate(ai_req)
        
        if not ai_res.content:
            raise HTTPException(status_code=500, detail="Empty response from AI Provider")
            
        import json
        try:
            parsed = json.loads(ai_res.content)
            return parsed
        except json.JSONDecodeError:
            import logging
            logging.error(f"Failed to parse AI response as JSON: {ai_res.content}")
            raise HTTPException(status_code=500, detail="Invalid JSON format from AI Provider")
            
    except Exception as e:
        import logging
        logging.exception("Error in /api/v1/emotional/converse")
        raise HTTPException(status_code=500, detail=str(e))
