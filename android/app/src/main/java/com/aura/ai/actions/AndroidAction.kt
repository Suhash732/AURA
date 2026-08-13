package com.aura.ai.actions

import android.content.Context

interface AndroidAction<TInput, TOutput> {
    val capabilityId: String
    val requiredPermission: String?
    
    fun execute(context: Context, input: TInput): AndroidActionResult<TOutput>
}
