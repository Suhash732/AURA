package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import kotlin.math.PI
import java.text.DecimalFormat

data class GeometryParseResult(override val moduleId: String, val type: String, val shape: String, val params: Map<String, Double>) : MathParseResult

class GeometryModule : MathModule {
    override val moduleId: String = "GEOMETRY"

    private val regexCircle = Regex("""(?:area|circumference)\s*of\s*(?:a\s*)?circle\s*with\s*radius\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regexRect = Regex("""(?:area|perimeter)\s*of\s*(?:a\s*)?rectangle\s*([\d\.]+)\s*by\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        val isArea = text.contains("area", ignoreCase = true)
        val isPerimeter = text.contains("perimeter", ignoreCase = true) || text.contains("circumference", ignoreCase = true)
        
        regexCircle.find(text)?.let {
            val type = if (isArea) "AREA" else "PERIMETER"
            return GeometryParseResult(moduleId, type, "CIRCLE", mapOf("radius" to it.groupValues[1].toDouble()))
        }
        
        regexRect.find(text)?.let {
            val type = if (isArea) "AREA" else "PERIMETER"
            return GeometryParseResult(moduleId, type, "RECTANGLE", mapOf("l" to it.groupValues[1].toDouble(), "w" to it.groupValues[2].toDouble()))
        }
        
        // Extended logic for square, triangle, etc. can be added here
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is GeometryParseResult) return MathResult(false)
        val res = when (input.shape) {
            "CIRCLE" -> {
                val r = input.params["radius"] ?: 0.0
                if (input.type == "AREA") PI * r * r else 2 * PI * r
            }
            "RECTANGLE" -> {
                val l = input.params["l"] ?: 0.0
                val w = input.params["w"] ?: 0.0
                if (input.type == "AREA") l * w else 2 * (l + w)
            }
            else -> return MathResult(false)
        }
        return MathResult(true, res, DecimalFormat("#.########").format(res), moduleId = moduleId)
    }
}