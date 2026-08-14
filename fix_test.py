import os

base = "android/app/src/test/java/com/aura/ai/device/DeviceCapabilityExecutorTest.kt"
with open(base, "r") as f:
    content = f.read()

content = content.replace("private lateinit classUnderTest: DeviceCapabilityExecutor", "private lateinit var classUnderTest: DeviceCapabilityExecutor")

with open(base, "w") as f:
    f.write(content)
print("Fixed DeviceCapabilityExecutorTest.kt")
