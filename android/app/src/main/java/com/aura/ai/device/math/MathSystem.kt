package com.aura.ai.device.math

import com.aura.ai.device.math.modules.*

object MathSystem {
    val registry = MathModuleRegistry()

    init {
        // Order matters for some overlap cases (e.g. Scientific Notation vs Arithmetic)
        registry.register(PercentageModule())
        registry.register(PowerRootModule())
        registry.register(StatisticsModule())
        registry.register(GeometryModule())
        registry.register(TrigonometryModule())
        registry.register(EquationSolverModule())
        registry.register(LogarithmModule())
        registry.register(CombinatoricsModule())
        registry.register(DateMathModule())
        registry.register(FinancialMathModule())
        registry.register(UnitConversionModule())
        registry.register(ScientificNotationModule())
        registry.register(FractionModule())
        // Basic arithmetic goes last as fallback
        registry.register(BasicArithmeticModule())
    }
}