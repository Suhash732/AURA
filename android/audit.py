import os
import re

handlers_dir = "app/src/main/java/com/aura/ai/device"
results = []

for root, _, files in os.walk(handlers_dir):
    for file in files:
        if file.endswith("CapabilityHandler.kt"):
            path = os.path.join(root, file)
            with open(path, "r", encoding="utf-8") as f:
                content = f.read()
            
            # Find capability names
            caps = set(re.findall(r'"ANDROID_[A-Z_]+"', content))
            
            # Find return ClientActionResult
            returns = re.findall(r'ClientActionResult\s*\([^)]*\)', content)
            
            results.append(f"--- {file} ---")
            results.append("Capabilities: " + ", ".join(caps))
            results.append("Returns:")
            for r in returns:
                # Clean up newlines for display
                r_clean = re.sub(r'\s+', ' ', r)
                results.append("  " + r_clean)

with open("handler_audit.txt", "w", encoding="utf-8") as f:
    f.write("\n".join(results))
print("Audit saved to handler_audit.txt")
