import os
import shutil

handlers_dir = "app/src/main/java/com/aura/ai/device"
for root, _, files in os.walk(handlers_dir):
    for file in files:
        if file.endswith(".bak"):
            src = os.path.join(root, file)
            dst = src[:-4] # remove .bak
            shutil.copy2(src, dst)
print("Restored.")
