package com.aura.ai.voice.productivity

import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.productivity.ProductivityCapabilities
import java.util.UUID

object ProductivityCommandParser {
    
    fun isDeterministicProductivityCommand(text: String): Boolean {
        val normalized = normalize(text)
        return normalized.contains("goal") || 
               normalized.contains("habit") || 
               normalized.contains("streak") || 
               normalized.contains("productivity") ||
               normalized.contains("save") ||
               normalized.contains("saving")
    }

    private fun normalize(text: String): String {
        return text.lowercase().trim().replace(Regex("\\s+"), " ").replace("," , "")
    }

    fun parse(command: String, normalizedCommand: String): ClientToolCall? {
        val normalized = normalize(normalizedCommand)
        
        if (normalized.matches(Regex(".*(add|put|i saved|i finished|i ran|i read|i lost|i studied).*goal.*")) || 
            normalized.matches(Regex(".*add.*to my.*goal.*")) ||
            normalized.matches(Regex(".*update my.*goal.*by.*"))) {
            var amount = 0L
            val amountMatch = Regex("([0-9.]+)").find(normalized)
            if (amountMatch != null) {
                // Determine if it's monetary by checking if the user said rupees, rs, etc.
                val isMoney = normalized.contains("rupee") || normalized.contains("rs") || normalized.contains("₹") || normalized.contains("saving") || normalized.contains("money")
                amount = parseAmount(amountMatch.groupValues[1], isMoney)
            }
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.GOAL_CONTRIBUTE, arguments = mapOf("rawCommand" to command, "amount" to amount.toDouble()))
        }

        if (normalized.matches(Regex(".*(mark|i completed|i finished|is done|completed my).*\\b(habit|workout|exercise|reading|meditation)\\b.*")) || 
            normalized.matches(Regex(".*(mark ).*(complete|done).*")) || 
            normalized.matches(Regex(".*i (exercised|read|meditated) today.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_COMPLETE, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*create a habit to.*|.*make a habit to.*|.*track.*(monday|tuesday|wednesday|thursday|friday|saturday|sunday|every day).*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_CREATE, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*what's my.*streak.*|.*what is my.*streak.*|.*longest streak.*|.*how many days have i.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.STREAK_QUERY, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*what habits do i have.*|.*which habits.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_QUERY, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*pause my.*habit.*"))) return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_PAUSE, arguments = mapOf("rawCommand" to command))
        if (normalized.matches(Regex(".*resume my.*habit.*"))) return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_RESUME, arguments = mapOf("rawCommand" to command))
        if (normalized.matches(Regex(".*delete my.*habit.*"))) return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_DELETE, arguments = mapOf("rawCommand" to command))
        if (normalized.matches(Regex(".*undo my.*(completion|done|habit).*"))) return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.HABIT_UNDO, arguments = mapOf("rawCommand" to command))

        if (normalized.matches(Regex(".*update.*goal.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.GOAL_UPDATE, arguments = mapOf("rawCommand" to command))
        }

        // GOAL CREATION
        if (normalized.matches(Regex(".*create a goal to.*|.*create a goal of.*|.*set a goal of.*|.*set a goal to.*|.*want to save.*|.*my goal is to.*|.*create a savings goal.*|.*create goal save.*|.*make a goal to.*"))) {
            
            // Extract the core verb and objective
            val verbMatch = Regex("(save|lose|read|run|study|complete|meditate|drink|visit|learn|write|practice|reduce|walk)\\s+([0-9.]+)\\s*([a-zA-Z]+)?").find(normalized)
            
            var title = "New Goal"
            var targetAmount = 0L
            var unit = "units"
            var measurementType = "CUSTOM"
            var direction = "INCREASE"
            var category = "CUSTOM"
            var isMoney = false
            
            if (verbMatch != null) {
                val verb = verbMatch.groupValues[1]
                val amountStr = verbMatch.groupValues[2]
                val unitStr = verbMatch.groupValues[3].takeIf { it.isNotBlank() } ?: ""
                
                // Classify
                when (verb) {
                    "save" -> { direction = "INCREASE"; measurementType = "MONEY"; category = "FINANCE" }
                    "lose", "reduce" -> { direction = "DECREASE"; measurementType = "WEIGHT"; category = "HEALTH" }
                    "read" -> { direction = "INCREASE"; measurementType = "COUNT"; category = "READING" }
                    "run", "walk" -> { direction = "INCREASE"; measurementType = "DISTANCE"; category = "FITNESS" }
                    "study", "learn" -> { direction = "INCREASE"; measurementType = "DURATION"; category = "LEARNING" }
                    "drink" -> { direction = "INCREASE"; measurementType = "VOLUME"; category = "HEALTH" }
                    "complete", "meditate", "visit", "write", "practice" -> { direction = "INCREASE"; measurementType = "COUNT"; category = "PERSONAL" }
                }
                
                isMoney = measurementType == "MONEY" || normalized.contains("rupee") || normalized.contains("rs") || normalized.contains("₹")
                if (isMoney) {
                    measurementType = "MONEY"
                    unit = "INR"
                    category = "FINANCE"
                } else if (unitStr.isNotBlank()) {
                    unit = unitStr
                }
                
                targetAmount = parseAmount(amountStr, isMoney, unitStr)
                
                // Construct a natural title
                title = "${verb.replaceFirstChar { it.uppercase() }} $amountStr ${if(isMoney) "" else unit}".trim()
                if (isMoney) {
                    title = "Save ₹$amountStr"
                }
            } else {
                // Fallback extraction
                val amountMatch = Regex("([0-9.]+)\\s*([a-zA-Z]+)?").find(normalized)
                if (amountMatch != null) {
                    val amountStr = amountMatch.groupValues[1]
                    val unitStr = amountMatch.groupValues[2]
                    
                    isMoney = normalized.contains("rupee") || normalized.contains("rs") || normalized.contains("₹") || normalized.contains("save") || normalized.contains("saving") || normalized.contains("money")
                    if (isMoney) {
                        measurementType = "MONEY"
                        unit = "INR"
                        category = "FINANCE"
                    } else if (unitStr.isNotBlank()) {
                        unit = unitStr
                    }
                    targetAmount = parseAmount(amountStr, isMoney, unitStr)
                    title = if (isMoney) "Save ₹$amountStr" else "Goal: $amountStr $unit"
                }
            }
            
            return ClientToolCall(
                id = UUID.randomUUID().toString(), 
                name = ProductivityCapabilities.GOAL_CREATE, 
                arguments = mapOf(
                    "title" to title, 
                    "targetAmount" to targetAmount.toDouble(), 
                    "unit" to unit,
                    "measurementType" to measurementType,
                    "direction" to direction,
                    "category" to category
                )
            )
        }
        
        if (normalized.matches(Regex(".*how much (have i|more do i).*goal.*|.*what's my goal progress.*|.*what goals do i have.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.GOAL_QUERY, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*delete.*goal.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.GOAL_DELETE, arguments = mapOf("rawCommand" to command))
        }
        if (normalized.matches(Regex(".*archive my.*goal.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.GOAL_ARCHIVE, arguments = mapOf("rawCommand" to command))
        }
        
        if (normalized.matches(Regex(".*show my productivity.*|.*productivity dashboard.*|.*what do i have today.*|.*what is my plan for today.*|.*show today's dashboard.*"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = ProductivityCapabilities.DASHBOARD_QUERY, arguments = mapOf("rawCommand" to command))
        }

        return null
    }

    private fun parseAmount(str: String, isMoney: Boolean, unitStr: String = ""): Long {
        var value = 0.0
        val cleanStr = str.replace("k", "")
        value = cleanStr.toDoubleOrNull() ?: 0.0
        if (str.endsWith("k") || unitStr.lowercase() == "k") {
            value *= 1000
        }
        var minor = value.toLong()
        if (isMoney) {
            minor *= 100
        }
        return minor
    }
}