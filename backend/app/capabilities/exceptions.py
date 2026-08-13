class CapabilityError(Exception): pass
class CapabilityAuthorizationError(CapabilityError): pass
class CapabilityValidationError(CapabilityError): pass
class CapabilityExecutionError(CapabilityError): pass
class CapabilityVerificationError(CapabilityError): pass
