from fastapi import FastAPI
from app.automation.scheduler import scheduler
from pydantic import BaseModel
from app.api.routers import ai, orchestrator, memory
from app.core.database import engine, Base
import logging

logging.basicConfig(level=logging.INFO)

# Create database tables
Base.metadata.create_all(bind=engine)

app = FastAPI(title="AURA AI Backend", version="1.0.0")

@app.on_event("startup")
def startup_event():
    scheduler.start()

@app.on_event("shutdown")
def shutdown_event():
    scheduler.stop()


app.include_router(ai.router)
app.include_router(orchestrator.router)
app.include_router(memory.router)
from app.api.routers import context, tasks, goals, automations
app.include_router(context.router)
app.include_router(tasks.router)
app.include_router(goals.router)
app.include_router(automations.router)

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
