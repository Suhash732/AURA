package com.aura.ai.scratch

import com.aura.ai.voice.finance.FinanceCommandParser

fun main() {
    val text1 = "i have 5000 this week"
    val result1 = FinanceCommandParser.parse(text1, text1)
    println("Result 1: $result1")
    
    val text2 = "i have spent 100 on food"
    val result2 = FinanceCommandParser.parse(text2, text2)
    println("Result 2: $result2")
}
