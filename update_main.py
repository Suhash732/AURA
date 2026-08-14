import os

base = "backend/app/main.py"
with open(base, "r") as f:
    content = f.read()

import_statement = "from app.api import devices"
include_statement = "app.include_router(devices.router, prefix=\"/devices\")"

if import_statement not in content:
    content = content.replace('app.include_router(notifications.router)', 'app.include_router(notifications.router)\n' + import_statement + '\n' + include_statement)
    with open(base, "w") as f:
        f.write(content)
    print("Updated main.py")
else:
    print("Already updated")
