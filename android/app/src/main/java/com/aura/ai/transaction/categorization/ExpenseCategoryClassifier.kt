package com.aura.ai.transaction.categorization

import com.aura.ai.domain.finance.FinanceCategory

object ExpenseCategoryClassifier {
    fun classify(merchant: String?, description: String?): FinanceCategory {
        if (merchant == null && description == null) return FinanceCategory.OTHER

        val lowerText = ((merchant ?: "") + " " + (description ?: "")).lowercase()

        return when {
            // Food
            lowerText.contains("restaurant") || lowerText.contains("cafe") || 
            lowerText.contains("swiggy") || lowerText.contains("zomato") || 
            lowerText.contains("food") || lowerText.contains("kfc") || lowerText.contains("mcdonalds") -> FinanceCategory.FOOD
            
            // Groceries
            lowerText.contains("grocery") || lowerText.contains("supermarket") || 
            lowerText.contains("blinkit") || lowerText.contains("zepto") || 
            lowerText.contains("instamart") || lowerText.contains("mart") || lowerText.contains("bigbasket") -> FinanceCategory.GROCERIES
            
            // Transport
            lowerText.contains("uber") || lowerText.contains("ola") || 
            lowerText.contains("rapido") || lowerText.contains("metro") || 
            lowerText.contains("irctc") || lowerText.contains("taxi") || lowerText.contains("bus") -> FinanceCategory.TRANSPORT
            
            // Petrol
            lowerText.contains("petrol") || lowerText.contains("fuel") || 
            lowerText.contains("hpcl") || lowerText.contains("bpcl") || 
            lowerText.contains("ioc") || lowerText.contains("indian oil") -> FinanceCategory.PETROL
            
            // Entertainment
            lowerText.contains("movie") || lowerText.contains("bookmyshow") || 
            lowerText.contains("pvr") || lowerText.contains("inox") || 
            lowerText.contains("netflix") || lowerText.contains("spotify") || lowerText.contains("game") -> FinanceCategory.ENTERTAINMENT
            
            // Shopping
            lowerText.contains("amazon") || lowerText.contains("flipkart") || 
            lowerText.contains("myntra") || lowerText.contains("ajio") || 
            lowerText.contains("store") || lowerText.contains("mall") || lowerText.contains("shopping") -> FinanceCategory.SHOPPING
            
            // Bills
            lowerText.contains("electricity") || lowerText.contains("water") || 
            lowerText.contains("recharge") || lowerText.contains("jio") || 
            lowerText.contains("airtel") || lowerText.contains("vi") || lowerText.contains("bill") -> FinanceCategory.BILLS
            
            // Health
            lowerText.contains("pharmacy") || lowerText.contains("apollo") || 
            lowerText.contains("hospital") || lowerText.contains("clinic") || 
            lowerText.contains("medical") -> FinanceCategory.HEALTH
            
            else -> FinanceCategory.OTHER
        }
    }
}
