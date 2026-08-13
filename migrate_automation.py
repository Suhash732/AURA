import os
import subprocess

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# Make sure alembic can discover the new models
# We already added import to app.core.database in previous script
subprocess.run([r".\.venv\Scripts\alembic.exe", "revision", "--autogenerate", "-m", "add_automations_table"], check=True)
subprocess.run([r".\.venv\Scripts\alembic.exe", "upgrade", "head"], check=True)

print("Migration completed.")
