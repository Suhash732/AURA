import os

file_path = "app/src/main/java/com/aura/ai/device/DeviceCapabilityExecutor.kt"
with open(file_path, "r", encoding="utf-8") as f:
    content = f.read()

# Fix CalculatorCapabilityHandler instantiation
content = content.replace("private val calculatorHandler by lazy { CalculatorCapabilityHandler(context) }",
"private val calculatorHandler by lazy { CalculatorCapabilityHandler(context, com.aura.ai.device.math.MathSystem.registry) }")

with open(file_path, "w", encoding="utf-8") as f:
    f.write(content)
print("Updated DeviceCapabilityExecutor.kt")
