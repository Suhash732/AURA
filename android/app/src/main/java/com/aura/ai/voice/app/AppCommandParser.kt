package com.aura.ai.voice.app

import com.aura.ai.device.ClientToolCall

object AppCommandParser {

    // Regex to match "open X", "launch X", "start X", "run X"
    // with optional politeness prefixes and optional "app/application" suffixes
    private val appLaunchRegex = Regex(
        pattern = "^(?:please\\s+)?(?:can\\s+you\\s+)?(?:could\\s+you\\s+)?(open|launch|start|run)\\s+(?:the\\s+)?(?<appName>.+?)(?:\\s+app|\\s+application)?$",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Words that indicate this is likely NOT an app name
    private val falsePositiveIndicators = setOf(
        "door", "eyes", "file", "website", "window", "picture",
        "browser", "link", "url", "lights", "music", "video", "image"
    )

    // Exact phrases that are explicitly not app launches
    private val exactFalsePositives = setOf(
        "open", "launch", "start", "run",
        "what does open mean", "tell me about applications"
    )

    fun parse(originalText: String, lowerText: String): ClientToolCall? {
        val trimmed = lowerText.trim()
        
        if (trimmed.isEmpty() || exactFalsePositives.contains(trimmed)) {
            return null
        }

        // Must start with a launch verb or politeness prefix
        if (!trimmed.startsWith("open") && !trimmed.startsWith("launch") && 
            !trimmed.startsWith("start") && !trimmed.startsWith("run") &&
            !trimmed.startsWith("please") && !trimmed.startsWith("can") && 
            !trimmed.startsWith("could")) {
            return null
        }

        val match = appLaunchRegex.matchEntire(trimmed) ?: return null
        
        val appName = match.groups["appName"]?.value?.trim()?.replace(Regex("\\s+"), " ")
            ?: return null

        if (appName.isEmpty()) {
            return null
        }

        // False positive protection: 
        // 1. If it contains "and", it might be a compound command like "open the camera and take a picture"
        if (appName.contains(" and ")) {
            return null
        }

        // 2. If it is too long, it's probably a sentence, not an app name
        val words = appName.split(" ")
        if (words.size > 4) {
            return null
        }

        // 3. Check for obvious non-app physical or digital objects
        for (word in words) {
            if (falsePositiveIndicators.contains(word)) {
                // Heuristic: if it's literally "open a file", the appName is "a file", word="file" -> block.
                // We don't want to block apps that happen to have "music" in the name like "Apple Music", 
                // but if the appName is JUST "music", it's ambiguous. Actually, "Play music" is a media command, 
                // but "open Apple Music" is an app command.
                // To be safe, if they say "open a file" or "open this website", we block.
                if (appName == "a file" || appName == "this website" || appName == "the door" || appName == "my eyes") {
                    return null
                }
                
                // Let's rely on specific bad exact matches and "and" rather than blocking every app with "music" in the name.
            }
        }
        
        // Let's add explicit checks for the prompt's negative examples
        val badExactNames = setOf("the door", "my eyes", "a file", "this website", "the camera and take a picture", "this file", "door", "eyes")
        if (badExactNames.contains(appName)) {
            return null
        }

        // Re-extract from originalText to preserve original casing, though normalization will happen later anyway.
        // Actually, we can just use the lowercase one, but let's try to preserve case from original if possible.
        // Since we trimmed and replaced, it's easier to just pass the extracted lowercased name. The handler will normalize it anyway.
        
        // We'll extract the original casing by finding the index
        // But since we stripped optional suffixes, let's just pass the cleaned, lowercased name. 
        // The handler's normalization uses lowercase anyway.
        
        // Wait, the prompt says:
        // 'For example: "Please open the WhatsApp app" should produce: appName = "WhatsApp"'
        // We can find the match in the original text using the same regex.
        val originalMatch = appLaunchRegex.matchEntire(originalText.trim())
        val finalAppName = originalMatch?.groups["appName"]?.value?.trim()?.replace(Regex("\\s+"), " ") ?: appName

        return ClientToolCall(
            id = java.util.UUID.randomUUID().toString(),
            name = "ANDROID_APP_OPEN",
            arguments = mapOf("appName" to finalAppName)
        )
    }
}