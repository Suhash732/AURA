import asyncio
import logging
from app.core.database import SessionLocal
from app.services.automation import AutomationService
import os

logger = logging.getLogger(__name__)

class SchedulerConfig:
    enabled = os.getenv("AUTOMATION_SCHEDULER_ENABLED", "true").lower() == "true"
    interval = 10 # seconds

class AutomationScheduler:
    def __init__(self):
        self.running = False
        self.task = None

    async def _loop(self):
        while self.running:
            try:
                with SessionLocal() as db:
                    svc = AutomationService(db)
                    svc.execute_due_automations()
            except Exception as e:
                logger.error(f"Scheduler error: {e}")
            await asyncio.sleep(SchedulerConfig.interval)

    def start(self):
        if SchedulerConfig.enabled and not self.running:
            self.running = True
            self.task = asyncio.create_task(self._loop())
            logger.info("Automation Scheduler started.")

    def stop(self):
        self.running = False
        if self.task:
            self.task.cancel()
            logger.info("Automation Scheduler stopped.")

scheduler = AutomationScheduler()
