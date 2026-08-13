import os
import subprocess

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Create Baseline Migration for existing database
print("Generating baseline migration for memories...")
subprocess.run([".\\.venv\\Scripts\\alembic.exe", "revision", "--autogenerate", "-m", "baseline_memories"])

# Stamp the existing database as having this baseline applied
print("Stamping database...")
subprocess.run([".\\.venv\\Scripts\\alembic.exe", "stamp", "head"])

# 2. Create Models (Task and Goal)
os.makedirs("app/models", exist_ok=True)

with open("app/models/task.py", "w") as f:
    f.write("""from sqlalchemy import Column, String, DateTime, Boolean, ForeignKey, Index
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class TaskModel(Base):
    __tablename__ = "tasks"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    title = Column(String, nullable=False)
    description = Column(String, nullable=True)
    status = Column(String, nullable=False, default="PENDING")
    priority = Column(String, nullable=False, default="MEDIUM")
    due_at = Column(DateTime(timezone=True), nullable=True, index=True)
    goal_id = Column(String, ForeignKey("goals.id", ondelete="SET NULL"), nullable=True, index=True)
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now)
    completed_at = Column(DateTime(timezone=True), nullable=True)
    is_active = Column(Boolean, default=True, index=True)
    metadata_json = Column(String, nullable=True)
""")

with open("app/models/goal.py", "w") as f:
    f.write("""from sqlalchemy import Column, String, Float, DateTime, Boolean, Index
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class GoalModel(Base):
    __tablename__ = "goals"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    title = Column(String, nullable=False)
    description = Column(String, nullable=True)
    status = Column(String, nullable=False, default="ACTIVE")
    target_value = Column(Float, nullable=True)
    current_value = Column(Float, nullable=False, default=0.0)
    unit = Column(String, nullable=True)
    deadline = Column(DateTime(timezone=True), nullable=True)
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now)
    completed_at = Column(DateTime(timezone=True), nullable=True)
    is_active = Column(Boolean, default=True, index=True)
    metadata_json = Column(String, nullable=True)
""")

# 3. Update env.py to include new models
with open("alembic/env.py", "r") as f:
    env_content = f.read()

env_content = env_content.replace(
    "# We will add TaskModel and GoalModel here later",
    "from app.models.task import TaskModel\nfrom app.models.goal import GoalModel"
)
with open("alembic/env.py", "w") as f:
    f.write(env_content)

# 4. Generate migration for Tasks and Goals
print("Generating migration for tasks and goals...")
subprocess.run([".\\.venv\\Scripts\\alembic.exe", "revision", "--autogenerate", "-m", "add_tasks_and_goals"])

# 5. Apply the migration
print("Upgrading database...")
subprocess.run([".\\.venv\\Scripts\\alembic.exe", "upgrade", "head"])

print("Database migration completed.")
