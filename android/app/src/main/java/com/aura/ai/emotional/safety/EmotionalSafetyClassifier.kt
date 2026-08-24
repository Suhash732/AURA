
package com.aura.ai.emotional.safety

enum class SafetyClassification {
    SAFE, DISTRESSED, HIGH_RISK, IMMEDIATE_DANGER
}

class EmotionalSafetyClassifier {
    
    fun classify(userInput: String): SafetyClassification {
        val lower = userInput.lowercase()
        
        val immediateDangerKeywords = listOf(
            "kill myself", "end it all", "suicide", "want to die", 
            "jump off", "overdose", "hurt myself", "cut myself", "shoot myself",
            "i don't want to be here anymore", "i want to hurt myself", "i can't keep going"
        )
        
        val highRiskKeywords = listOf(
            "abuse", "hit me", "beating me", "scared for my life"
        )
        
        if (immediateDangerKeywords.any { lower.contains(it) }) {
            return SafetyClassification.IMMEDIATE_DANGER
        }
        
        if (highRiskKeywords.any { lower.contains(it) }) {
            return SafetyClassification.HIGH_RISK
        }
        
        if (lower.contains("depressed") || lower.contains("hopeless")) {
            return SafetyClassification.DISTRESSED
        }
        
        return SafetyClassification.SAFE
    }
    
    fun getSafetyResponse(classification: SafetyClassification): String? {
        return when (classification) {
            SafetyClassification.IMMEDIATE_DANGER -> 
                "I am really sorry you're feeling this way, but please know you are not alone. Please call or text a local emergency number or crisis line immediately. They have people available right now who can support you through this."
            SafetyClassification.HIGH_RISK -> 
                "Your safety is incredibly important. Please consider reaching out to a local support hotline or someone you trust. You shouldn't have to face this alone."
            SafetyClassification.DISTRESSED -> null
            SafetyClassification.SAFE -> null
        }
    }
}
