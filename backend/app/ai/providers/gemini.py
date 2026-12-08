import os
from google import genai
from google.genai import types
from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse, Role, AIToolCall
from app.ai.exceptions import AIProviderError

class GeminiAIProvider(AIProvider):
    def __init__(self):
        self.api_key = os.getenv("GEMINI_API_KEY")
        if not self.api_key:
            raise AIProviderError("GEMINI_API_KEY is not set")
            
        self.client = genai.Client(api_key=self.api_key)
        self.default_model = "gemini-3.6-flash"
        
    async def generate(self, request: AIRequest) -> AIResponse:
        model_name = request.model or self.default_model
        
        system_instruction = None
        raw_contents = []
        
        for msg in request.messages:
            if msg.role == Role.SYSTEM:
                system_instruction = msg.content
            elif msg.role == Role.USER:
                raw_contents.append({"role": "user", "text": msg.content})
            elif msg.role == Role.ASSISTANT:
                raw_contents.append({"role": "model", "text": msg.content or " "})
                
        # Merge consecutive same roles
        contents = []
        for rc in raw_contents:
            if not contents:
                contents.append(types.Content(role=rc["role"], parts=[types.Part.from_text(text=rc["text"])]))
            else:
                last_content = contents[-1]
                if last_content.role == rc["role"]:
                    # append to existing parts
                    last_content.parts.append(types.Part.from_text(text="\n\n" + rc["text"]))
                else:
                    contents.append(types.Content(role=rc["role"], parts=[types.Part.from_text(text=rc["text"])]))

        config_kwargs = {}
        if system_instruction:
            config_kwargs["system_instruction"] = system_instruction
        if request.response_schema:
            config_kwargs["response_mime_type"] = "application/json"
            config_kwargs["response_schema"] = request.response_schema
        if request.temperature is not None:
            config_kwargs["temperature"] = request.temperature
            
        config = types.GenerateContentConfig(**config_kwargs)
        
        try:
            response = await self.client.aio.models.generate_content(
                model=model_name,
                contents=contents,
                config=config
            )
            
            return AIResponse(
                content=response.text,
                provider="gemini",
                model=model_name,
                finish_reason="stop",
                tool_calls=None
            )
        except Exception as e:
            raise AIProviderError(f"Gemini API Error: {str(e)}")
