package com.aura.ai.emotional.support

import com.aura.ai.emotional.context.EmotionalContext

class EmotionalProblemSolver {
    
    fun generateSupportResponse(userInput: String, context: EmotionalContext): String {
        val lowerInput = userInput.lowercase()
        
        if (lowerInput.contains("what should i do") || lowerInput.contains("advice") || lowerInput.contains("help me plan") || lowerInput.contains("help me figure out")) {
            return generateActionPlan(context)
        }
        
        if (lowerInput.contains("just listen")) {
            return "I'm here. I'm just listening. Take your time."
        }
        
        return "That sounds really tough. Is it the ${context.problem} itself that's bothering you the most, or something else?"
    }
    
    private fun generateActionPlan(context: EmotionalContext): String {
        if (context.topic == "Work") {
            return "Here's a thought: You can't control how your manager reacts, but you can control how you document your work. Would you like to plan what to say to them tomorrow?"
        }
        if (context.topic == "Study") {
            return "Exams can be overwhelming. What if we break it down? 1. Identify the hardest subject. 2. Study it for just 20 minutes today. Does that sound manageable?"
        }
        return "Let's take it one step at a time. What is one small thing you can control right now?"
    }
}