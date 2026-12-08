from dotenv import load_dotenv; load_dotenv()
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from fastapi.middleware.cors import CORSMiddleware
from app.automation.scheduler import scheduler
from pydantic import BaseModel
from app.api.routers import ai, orchestrator, memory
from app.core.database import engine, Base
import logging

logging.basicConfig(level=logging.INFO)

# Create database tables
Base.metadata.create_all(bind=engine)

app = FastAPI(title="AURA AI Backend", version="1.0.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"], # NOTE: For production, this should be restricted
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

import time
from collections import defaultdict

MAX_REQUEST_SIZE_BYTES = 5 * 1024 * 1024 # 5 MB
rate_limits = defaultdict(lambda: [0, 0.0])
RATE_LIMIT = 200 # requests per minute per IP

@app.middleware("http")
async def security_middleware(request: Request, call_next):
    # 0. Rate Limiting Hardening (MVP)
    client_ip = request.client.host if request.client else "unknown"
    now = time.time()
    count, window_start = rate_limits[client_ip]
    if now - window_start > 60:
        rate_limits[client_ip] = [1, now]
    else:
        if count >= RATE_LIMIT:
            return JSONResponse(status_code=429, content={"detail": "Too many requests"})
        rate_limits[client_ip][0] += 1

    # 1. Request Size Hardening
    content_length = request.headers.get('content-length')
    if content_length and int(content_length) > MAX_REQUEST_SIZE_BYTES:
        return JSONResponse(
            status_code=413,
            content={"error": "request_too_large", "message": "Request size exceeds limit"}
        )
    
    response = await call_next(request)
    
    # 2. Security Headers
    response.headers["X-Content-Type-Options"] = "nosniff"
    response.headers["X-Frame-Options"] = "DENY"
    response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
    return response

@app.exception_handler(Exception)
async def global_exception_handler(request: Request, exc: Exception):
    logging.error(f"Unhandled exception: {str(exc)}")
    return JSONResponse(
        status_code=500,
        content={"error": "internal_error", "message": "An internal error occurred."}
    )

@app.on_event("startup")
def startup_event():
    scheduler.start()

@app.on_event("shutdown")
def shutdown_event():
    scheduler.stop()


from app.api.routers import ai, orchestrator, memory, emotional
from app.api.routers import context, tasks, goals, automations
from app.api.routers import notifications
from app.api import devices

app.include_router(ai.router)
app.include_router(orchestrator.router)
app.include_router(memory.router)
from app.api.routers import context
app.include_router(context.router)
app.include_router(context.router)
app.include_router(tasks.router)
app.include_router(goals.router)
app.include_router(automations.router)
from app.api.routers import notifications
app.include_router(notifications.router)
app.include_router(devices.router, prefix="/devices")

# Register emotional router separately
app.include_router(emotional.router, prefix="/api/v1/emotional", tags=["Emotional"])

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
