from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse, AIToolCall
import uuid

import re

class MockAIProvider(AIProvider):
    async def generate(self, request: AIRequest) -> AIResponse:
        last_msg = None
        for msg in reversed(request.messages):
            if msg.role == "user":
                last_msg = msg.content
                break
                
        if not last_msg or (request.messages and request.messages[-1].role == "tool"):
            content = "Mock AI response."
            if request.messages and request.messages[-1].role == "tool":
                tool_res = request.messages[-1].content or ""
                if "denied" in tool_res.lower():
                    content = "I could not perform that action due to missing permissions."
                elif "fail" in tool_res.lower() or "error" in tool_res.lower():
                    content = "The action failed to verify or execute."
                else:
                    content = "Action completed successfully."
            
            return AIResponse(
                content=content,
                provider="mock",
                model="mock-model",
                finish_reason="stop",
                usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
            )

        lower_msg = last_msg.lower()
        tool_calls = None
        finish_reason = "stop"
        content = None
        
        # Check alarm intents
        alarm_intents = ["set my alarm", "set an alarm", "wake me up", "wake me", "alarm at", "alarm for"]
        is_alarm_request = any(phrase in lower_msg for phrase in alarm_intents)
        
        # Avoid questions
        if is_alarm_request and "what time" not in lower_msg:
            # Parse time
            time_pattern = r"(?:at|to|for)?\s*(\d{1,2})(?:\s*[:.]\s*(\d{1,2}))?\s*(o'?clock|clock|am|pm|a\.m\.|p\.m\.)?"
            match = re.search(time_pattern, lower_msg)
            if match:
                hour_str = match.group(1)
                minute_str = match.group(2)
                modifier = match.group(3)
                
                hour = int(hour_str)
                minute = int(minute_str) if minute_str else 0
                
                if modifier:
                    modifier = modifier.replace(".", "")
                    if modifier == "pm" and hour < 12:
                        hour += 12
                    elif modifier == "am" and hour == 12:
                        hour = 0
                        
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="ANDROID_ALARM_CREATE", arguments={"hour": hour, "minute": minute})]
                finish_reason = "tool_calls"
        
        if tool_calls is None:
            if "remind me" in lower_msg or "create a task" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="TASK_CREATE", arguments={"title": "Finish the project", "due_time": "19:00"})]
                finish_reason = "tool_calls"
            elif "create a goal" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="GOAL_CREATE", arguments={"title": "Read 20 books"})]
                finish_reason = "tool_calls"
            elif "unknown tool" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="DELETE_EVERYTHING", arguments={})]
                finish_reason = "tool_calls"
            elif "invalid argument" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="ANDROID_ALARM_CREATE", arguments={"hour": "tomorrow", "minute": 0})]
                finish_reason = "tool_calls"
            elif "favorite language is python" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_WRITE", arguments={"fact": "User's favorite programming language is Python", "category": "PREFERENCE"})]
                finish_reason = "tool_calls"
            elif "what is my favorite language" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_SEARCH", arguments={"query": "favorite language", "categories": ["PREFERENCE"]})]
                finish_reason = "tool_calls"
            elif "forget everything" in lower_msg:
                tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_DELETE_ALL", arguments={})]
                finish_reason = "tool_calls"
            else:
                content = "Mock AI response."

        return AIResponse(
            content=content,
            tool_calls=tool_calls,
            provider="mock",
            model="mock-model",
            finish_reason=finish_reason,
            usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
        )
