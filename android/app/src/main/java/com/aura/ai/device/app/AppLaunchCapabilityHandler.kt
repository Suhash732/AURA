package com.aura.ai.device.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class AppLaunchCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_APP_OPEN") {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown App Launch Capability"
            )
        }

        val requestedAppName = request.arguments["appName"] as? String
        if (requestedAppName.isNullOrBlank()) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "App name is required"
            )
        }

        val pm = context.packageManager
        
        // Query all launchable apps
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        
        if (resolveInfos.isEmpty()) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "Could not discover any installed applications."
            )
        }

        // We will store matches with their score
        // 1 = Exact Match
        // 2 = Normalized Match
        // 3 = Contains / Partial Match
        val exactMatches = mutableListOf<ResolveInfo>()
        val normalizedMatches = mutableListOf<ResolveInfo>()
        val partialMatches = mutableListOf<ResolveInfo>()

        val normalizedRequestedName = normalizeForComparison(requestedAppName)

        for (info in resolveInfos) {
            val rawLabel = info.loadLabel(pm).toString()
            val normalizedLabel = normalizeForComparison(rawLabel)

            if (rawLabel.equals(requestedAppName, ignoreCase = true)) {
                exactMatches.add(info)
            } else if (normalizedLabel == normalizedRequestedName) {
                normalizedMatches.add(info)
            } else if (normalizedLabel.contains(normalizedRequestedName) || normalizedRequestedName.contains(normalizedLabel)) {
                // E.g. requested = "chrome", label = "google chrome"
                // E.g. requested = "google maps", label = "maps"
                partialMatches.add(info)
            }
        }

        val bestMatches = when {
            exactMatches.isNotEmpty() -> exactMatches
            normalizedMatches.isNotEmpty() -> normalizedMatches
            partialMatches.isNotEmpty() -> partialMatches
            else -> emptyList()
        }

        if (bestMatches.isEmpty()) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I couldn't find an installed app called $requestedAppName."
            )
        }

        // Handle ambiguity
        if (bestMatches.size > 1) {
            // Check if they all actually resolve to the same package (sometimes multiple activities in same app)
            val distinctPackages = bestMatches.map { it.activityInfo.packageName }.distinct()
            if (distinctPackages.size > 1) {
                return ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.USER_CONFIRMATION_REQUIRED,
                    message = "I found multiple apps matching that name. Which one should I open?"
                )
            }
        }

        // We have a single confident package match
        val targetInfo = bestMatches.first()
        val packageName = targetInfo.activityInfo.packageName
        val actualLabel = targetInfo.loadLabel(pm).toString()

        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "That app is installed, but I can't open it directly."
            )
        }

                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val isForeground = am.runningAppProcesses?.any { it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND && it.processName == context.packageName } == true
        val hasRecentTask = am.appTasks?.any { it.taskInfo?.baseActivity?.packageName == context.packageName } == true
        val isAllowedToLaunch = isForeground || hasRecentTask

        if (!isAllowedToLaunch && android.os.Build.VERSION.SDK_INT >= 29) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "Android prevented me from opening that app from the background. Please bring AURA to the foreground."
            )
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(launchIntent)
            ClientActionResult(
                status = "success", message = "Opening $actualLabel.", data = mapOf("packageName" to packageName)
            )
        } catch (e: android.content.ActivityNotFoundException) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "Failed to open $actualLabel."
            )
        } catch (e: SecurityException) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "Security error preventing $actualLabel from opening."
            )
        }
    }

    private fun normalizeForComparison(name: String): String {
        return name.lowercase()
            .replace(Regex("""[-_,.;:!?+*&%$#@~`\\/|()\[\]{}]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}

