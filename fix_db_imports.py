import os

def replace_in_file(filepath, old, new):
    with open(filepath, 'r') as f:
        content = f.read()
    if old in content:
        with open(filepath, 'w') as f:
            f.write(content.replace(old, new))
        print(f"Updated {filepath}")

replace_in_file("backend/app/models/device.py", "app.db.database", "app.core.database")
replace_in_file("backend/app/api/devices.py", "app.db.database", "app.core.database")
replace_in_file("backend/app/notifications/fcm.py", "app.db.database", "app.core.database")
replace_in_file("backend/tests/test_device_tokens.py", "app.db.database", "app.core.database")
