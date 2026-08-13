from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI(title="AURA AI Backend", version="1.0.0")

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
