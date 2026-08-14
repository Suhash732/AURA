import os

base = "backend/app/capabilities/registry.py"
with open(base, "r") as f:
    content = f.read()

content = content.replace('permission="DEVICE_ACCESS"', 'permission=None')

with open(base, "w") as f:
    f.write(content)
print("Removed DEVICE_ACCESS from registry")
