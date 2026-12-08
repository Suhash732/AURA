import os
import shutil

handlers_dir = "app/src/main/java/com/aura/ai/device"
for root, _, files in os.walk(handlers_dir):
    for file in files:
        if file.endswith(".kt"):
            src = os.path.join(root, file)
            dst = src + ".bak"
            shutil.copy2(src, dst)
print("Backups created.")
