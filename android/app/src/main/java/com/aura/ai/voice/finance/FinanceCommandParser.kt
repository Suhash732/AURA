package com.aura.ai.voice.finance

import com.aura.ai.device.ClientToolCall
import com.aura.ai.domain.finance.FinanceCategory
import java.util.UUID

object FinanceCommandParser {

    private val MONEY_REGEX = Regex("""(?:₹|rs\.?|rupees?)?\s*(\d+(?:[.,]\d+)?)\s*(?:k|thousand)?\s*(?:rupees?|inr)?""", RegexOption.IGNORE_CASE)

    fun parse(originalText: String, lowerText: String): ClientToolCall? {
        val amountMinorUnits = extractMoney(lowerText)
        val category = extractCategory(lowerText)
        val isExplicitExpense = lowerText.contains("spent") || lowerText.contains("paid") || lowerText.contains("bought") || lowerText.contains("cost") || lowerText.contains("expense")
        val isExplicitIncome = lowerText.startsWith("add") || lowerText.contains("received") || lowerText.contains("got paid") || lowerText.contains("salary")
        val isStartingFunds = lowerText.contains("this week") || lowerText.contains("this month") || lowerText.contains("available") || lowerText.startsWith("i have") || lowerText.contains("weekly money") || lowerText.contains("monthly money") || lowerText.contains("for this week") || lowerText.contains("for this month")
        val isExplicitBudget = lowerText.contains("budget")
        val isQuery = lowerText.contains("how much") || lowerText.contains("what is") || lowerText.contains("tell me") || lowerText.contains("show me")

        if (isQuery) {
            val isMonthly = lowerText.contains("month")
            val periodType = if (isMonthly) "MONTHLY" else "WEEKLY"
            if (lowerText.contains("spend") || lowerText.contains("spent") || category != FinanceCategory.OTHER) {
                val args = mutableMapOf<String, Any>("periodType" to periodType)
                if (category != FinanceCategory.OTHER) {
                    args["category"] = category.name
                }
                return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_GET_SPENDING", arguments = args)
            } else if (lowerText.contains("left") || lowerText.contains("balance") || lowerText.contains("money")) {
                return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_GET_BALANCE", arguments = mapOf("periodType" to periodType))
            }
        }

        // Period Resets
        if (lowerText.startsWith("reset ") || lowerText.startsWith("clear ") || lowerText.contains("start this week fresh") || lowerText.contains("start this month fresh")) {
            val isMonthly = lowerText.contains("month")
            val periodType = if (isMonthly) "MONTHLY" else "WEEKLY"
            return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_RESET_PERIOD", arguments = mapOf("periodType" to periodType))
        }
        
        // Historical Deletes
        if ((lowerText.startsWith("delete ") || lowerText.startsWith("remove ") || lowerText.startsWith("clear ")) && 
            (lowerText.contains("last month") || lowerText.contains("last week") || lowerText.contains("history"))) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_VALIDATION_ERROR", arguments = mapOf("reason" to "HISTORICAL_DELETE_NOT_SUPPORTED_VIA_VOICE_YET")) // Could add full support later if needed, but UI is safer for this. Actually let's implement basic.
        }

        
        if (lowerText.startsWith("undo")) {
            return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_UNDO", arguments = emptyMap())
        }
        
        val isEdit = lowerText.startsWith("change ") || lowerText.startsWith("correct ") || lowerText.startsWith("update ") || lowerText.startsWith("edit ")

        val isDelete = lowerText.startsWith("delete ") || lowerText.startsWith("remove ")

        if (isEdit || isDelete) {
            val args = mutableMapOf<String, Any>()
            
            // Extract the original target they want to modify
            val originalTargetMoney = extractMoney(lowerText.substringBefore(" to ", lowerText))
            
            // Extract the NEW target they want to set (if editing)
            val newMoney = extractMoney(lowerText.substringAfter(" to ", ""))
            
            // Attempt to determine the original category and new category
            // A simple heuristic: if there's " to " and category found after it, it's a new category.
            val toIndex = lowerText.indexOf(" to ")
            var originalCategory = FinanceCategory.OTHER
            var newCategory = FinanceCategory.OTHER
            if (toIndex != -1) {
                originalCategory = extractCategory(lowerText.substring(0, toIndex))
                newCategory = extractCategory(lowerText.substring(toIndex))
            } else {
                originalCategory = extractCategory(lowerText)
            }

            if (originalCategory != FinanceCategory.OTHER) args["targetCategory"] = originalCategory.name
            if (originalTargetMoney != null) args["targetAmountMinorUnits"] = originalTargetMoney.toDouble()

            if (isDelete) {
                if (lowerText.contains("last ") || args.isNotEmpty()) {
                    return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_DELETE_TRANSACTION", arguments = args)
                }
            } else if (isEdit) {
                if (newMoney != null) args["newAmountMinorUnits"] = newMoney.toDouble()
                if (newCategory != FinanceCategory.OTHER) args["newCategory"] = newCategory.name
                
                if (args.containsKey("newAmountMinorUnits") || args.containsKey("newCategory")) {
                    return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_UPDATE_TRANSACTION", arguments = args)
                }
            }
        }

        // If amount is missing but it's clearly a finance mutation command, we must still trap it locally.
        if (amountMinorUnits == null) {
            if (isExplicitExpense || category != FinanceCategory.OTHER || isExplicitIncome || isExplicitBudget) {
                return ClientToolCall(id = UUID.randomUUID().toString(), name = "ANDROID_FINANCE_VALIDATION_ERROR", arguments = mapOf("reason" to "MISSING_AMOUNT"))
            }
            return null
        }

        if (isExplicitBudget) {
            val isMonthly = lowerText.contains("month")
            val periodType = if (isMonthly) "MONTHLY" else "WEEKLY"
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_FINANCE_SET_BUDGET",
                arguments = mapOf("amountMinorUnits" to amountMinorUnits.toDouble(), "periodType" to periodType)
            )
        }

        // Distinguish Additional Income vs Starting Funds
        if (isStartingFunds && !isExplicitExpense && !isExplicitIncome && category == FinanceCategory.OTHER) {
            val isMonthly = lowerText.contains("month")
            val periodType = if (isMonthly) "MONTHLY" else "WEEKLY"
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_FINANCE_SET_PERIOD_FUNDS",
                arguments = mapOf(
                    "amountMinorUnits" to amountMinorUnits.toDouble(),
                    "periodType" to periodType
                )
            )
        }

        if (isExplicitIncome) {
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_FINANCE_ADD_INCOME",
                arguments = mapOf(
                    "amountMinorUnits" to amountMinorUnits.toDouble(),
                    "description" to extractDescription(originalText, "received", "got", "add")
                )
            )
        }

        // Expense (Default to expense if amount and category are present, even if "spent" is missing, e.g., "I have 100 on food")
        if (isExplicitExpense || category != FinanceCategory.OTHER) {
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_FINANCE_ADD_EXPENSE",
                arguments = mapOf(
                    "amountMinorUnits" to amountMinorUnits.toDouble(),
                    "category" to category.name,
                    "description" to extractDescription(originalText, "spent", "paid", "bought", "on", "for")
                )
            )
        }

        return null
    }

    private fun extractMoney(text: String): Long? {
        val match = MONEY_REGEX.find(text)
        if (match != null) {
            val numStr = match.groupValues[1].replace(",", "")
            val isK = text.substring(match.range).contains("k", ignoreCase = true) || text.substring(match.range).contains("thousand", ignoreCase = true)
            var amountDouble = numStr.toDoubleOrNull() ?: return null
            if (isK) amountDouble *= 1000
            return (amountDouble * 100).toLong()
        }
        return null
    }

    private fun extractCategory(text: String): FinanceCategory {
        return when {
            text.contains("food") || text.contains("lunch") || text.contains("dinner") || text.contains("breakfast") -> FinanceCategory.FOOD
            text.contains("petrol") || text.contains("fuel") || text.contains("diesel") -> FinanceCategory.PETROL
            text.contains("movie") || text.contains("ticket") || text.contains("entertainment") -> FinanceCategory.ENTERTAINMENT
            text.contains("grocery") || text.contains("groceries") -> FinanceCategory.GROCERIES
            text.contains("bill") || text.contains("electricity") -> FinanceCategory.BILLS
            text.contains("transport") || text.contains("bus") || text.contains("train") || text.contains("cab") -> FinanceCategory.TRANSPORT
            text.contains("shopping") || text.contains("clothes") -> FinanceCategory.SHOPPING
            text.contains("health") || text.contains("doctor") || text.contains("medicine") -> FinanceCategory.HEALTH
            text.contains("education") || text.contains("school") || text.contains("college") -> FinanceCategory.EDUCATION
            text.contains("travel") || text.contains("flight") -> FinanceCategory.TRAVEL
            else -> FinanceCategory.OTHER
        }
    }

    private fun extractDescription(text: String, vararg triggers: String): String {
        var lower = text.lowercase()
        var desc = text
        var found = false
        for (trigger in triggers) {
            val idx = lower.indexOf(trigger)
            if (idx != -1) {
                val after = text.substring(idx + trigger.length).trim()
                desc = after
                found = true
                break
            }
        }
        if (!found) {
            // Just use original text without money
            desc = text
        }
        // Remove known words from description like money values
        desc = desc.replace(Regex("""(?:₹|rs\.?|rupees?)?\s*(\d+(?:[.,]\d+)?)\s*(?:k|thousand)?\s*(?:rupees?|inr)?""", RegexOption.IGNORE_CASE), "").trim()
        desc = desc.replace(Regex("""^(on|for)\s+"""), "").trim()
        return if (desc.isEmpty()) "Expense" else desc
    }
}
