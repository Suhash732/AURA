import os
import subprocess

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# Initialize alembic
subprocess.run([".\\.venv\\Scripts\\alembic.exe", "init", "alembic"])

# Update alembic.ini
with open("alembic.ini", "r") as f:
    ini_content = f.read()

ini_content = ini_content.replace(
    "sqlalchemy.url = driver://user:pass@localhost/dbname",
    "sqlalchemy.url = sqlite:///./aura_dev.db"
)

with open("alembic.ini", "w") as f:
    f.write(ini_content)

# Update alembic/env.py
with open("alembic/env.py", "r") as f:
    env_content = f.read()

env_imports = """
import sys
import os
sys.path.insert(0, os.path.dirname(os.path.dirname(__file__)))
from app.core.database import Base
from app.models.memory import MemoryModel
# We will add TaskModel and GoalModel here later
target_metadata = Base.metadata
"""

env_content = env_content.replace("target_metadata = None", env_imports)

with open("alembic/env.py", "w") as f:
    f.write(env_content)

print("Alembic initialized successfully.")
