# Capability Gateway

The Capability Gateway replaces the simple Tool Registry to provide a robust security and capability boundary for AURA.

## Architecture
`Orchestrator -> CapabilityGateway -> Authorization -> Validation -> Execution -> Verification`

## Models
Capabilities define their inputs, outputs, permissions, and `RiskLevel`. Future user confirmation UI will inspect the risk level and the `requires_confirmation` flag to prompt the user before execution.

## Authorization
Before any execution, the authorization layer enforces the mock policy and checks if the capability is globally enabled.

## Security
The AI orchestrator cannot bypass the Gateway. LLM-generated JSON is mapped to stable Capability IDs (e.g. `ANDROID_ALARM_CREATE`), avoiding any dynamic loading of shell scripts or arbitrary Python.
