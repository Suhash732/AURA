package com.aura.ai.device.math

sealed class MathErrorType {
    object DivisionByZero : MathErrorType()
    object InvalidSyntax : MathErrorType()
    object InvalidDomain : MathErrorType()
    object Overflow : MathErrorType()
    object Underflow : MathErrorType()
    object MissingOperand : MathErrorType()
    object InvalidDate : MathErrorType()
    object InvalidUnit : MathErrorType()
    object UnknownUnit : MathErrorType()
    object AmbiguousRequest : MathErrorType()
    object UnsupportedEquation : MathErrorType()
    object GeneralError : MathErrorType()
}

data class MathError(
    val type: MathErrorType,
    val message: String
)

data class MathResult(
    val success: Boolean,
    val result: Any? = null,
    val formattedResult: String? = null,
    val error: MathError? = null,
    val moduleId: String? = null
)

interface MathParseResult {
    val moduleId: String
}

interface MathModule {
    val moduleId: String

    fun parse(text: String): MathParseResult?

    fun calculate(input: MathParseResult): MathResult
}

class MathModuleRegistry {
    private val modules = mutableListOf<MathModule>()

    fun register(module: MathModule) {
        modules.add(module)
    }

    fun getModules(): List<MathModule> = modules
    
    fun getModule(moduleId: String): MathModule? = modules.find { it.moduleId == moduleId }
}