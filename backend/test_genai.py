import os
import asyncio
from dotenv import load_dotenv
load_dotenv()
from google import genai
from google.genai import types
from pydantic import BaseModel, Field
from typing import List, Optional

class SituationUpdateSchema(BaseModel):
    title: Optional[str] = Field(description="Title of the underlying situation (e.g., 'Upcoming exam', 'Workplace conflict'). Null if no distinct situation is identified yet.")
    summary: Optional[str] = Field(description="Brief summary of the situation.")
    status: Optional[str] = Field(description="Must be ACTIVE, RESOLVED, or PAUSED")
    confidence: float = Field(description="Confidence from 0.0 to 1.0")

class FollowUpSchema(BaseModel):
    suggested: bool
    reason: Optional[str]
    suggestedTime: Optional[int]

class MemoryCandidateSchema(BaseModel):
    shouldRemember: bool
    content: Optional[str]

class EmotionalAiResponseSchema(BaseModel):
    reply: str = Field(description="The contextual response to the user.")
    supportMode: str = Field(description="Must be LISTENING, PROBLEM_SOLVING, or ACTION_PLAN")
    situationUpdate: Optional[SituationUpdateSchema]
    actionItems: List[str] = Field(default_factory=list)
    followUp: Optional[FollowUpSchema]
    memoryCandidate: Optional[MemoryCandidateSchema]

async def main():
    client = genai.Client()
    config = types.GenerateContentConfig(
        response_mime_type="application/json",
        response_schema=EmotionalAiResponseSchema,
        max_output_tokens=800,
        temperature=0.7
    )
    prompt = "Context: I've had a stressful day at work and I feel overwhelmed."
    response = await client.aio.models.generate_content(
        model="gemini-3.5-flash",
        contents=[prompt],
        config=config
    )
    print("Content:", repr(response.text))
    print("Finish Reason:", response.candidates[0].finish_reason if response.candidates else "No candidates")

asyncio.run(main())
