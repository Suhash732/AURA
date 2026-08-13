class OrchestratorError(Exception): pass
class ToolExecutionError(OrchestratorError): pass
class AuthorizationError(OrchestratorError): pass
class ValidationError(OrchestratorError): pass
class OrchestratorLimitError(OrchestratorError): pass
