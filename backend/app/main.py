from fastapi import FastAPI
from pydantic import BaseModel
from app.api.routers import ai

app = FastAPI(title="AURA AI Backend", version="1.0.0")
app.include_router(ai.router)

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
