package com.aura.ai.voice.navigation

import com.aura.ai.device.navigation.*
import com.aura.ai.device.ClientToolCall

class NavigationCommandParser {

    fun parse(transcript: String): ClientToolCall? {
        val lowerText = transcript.lowercase().trim()

        // 1. Prevent false positives
        if (isFalsePositive(lowerText)) {
            return null
        }

        // 2. Start/Stop navigation
        if (lowerText.matches(Regex("^(start navigation|start directions)$"))) {
            return buildCall(NavigationIntent(NavigationIntentType.START_NAVIGATION))
        }
        if (lowerText.matches(Regex("^(stop navigation|cancel navigation|stop directions)$"))) {
            return buildCall(NavigationIntent(NavigationIntentType.STOP_NAVIGATION))
        }

        // 3. Extract Travel Mode and Route Options
        val (options, cleanText) = extractOptions(lowerText)

        // 4. Try parsing intents sequentially based on specificity
        
        // A. Explicit Origin & Destination (e.g. directions from X to Y)
        parseFromTo(cleanText)?.let { (origin, dest) ->
            return buildCall(NavigationIntent(NavigationIntentType.NAVIGATE, origin = origin, destination = dest, routeOptions = options))
        }

        // B. Travel Time (ETA)
        parseEta(cleanText)?.let { dest ->
            return buildCall(NavigationIntent(NavigationIntentType.GET_TRAVEL_TIME, destination = dest, routeOptions = options))
        }

        // C. Distance
        parseDistance(cleanText)?.let { dest ->
            return buildCall(NavigationIntent(NavigationIntentType.GET_DISTANCE, destination = dest, routeOptions = options))
        }

        // D. Nearby Search
        parseNearby(cleanText)?.let { query ->
            return buildCall(NavigationIntent(NavigationIntentType.FIND_NEARBY, nearbyQuery = query, routeOptions = options))
        }

        // E. Navigate / Directions
        parseNavigate(cleanText)?.let { dest ->
            return buildCall(NavigationIntent(NavigationIntentType.NAVIGATE, destination = dest, routeOptions = options))
        }

        // F. Search Place
        parseSearch(cleanText)?.let { dest ->
            return buildCall(NavigationIntent(NavigationIntentType.SEARCH_PLACE, destination = dest, routeOptions = options))
        }

        return null
    }

    private fun buildCall(intent: NavigationIntent): ClientToolCall {
        return ClientToolCall(
            id = java.util.UUID.randomUUID().toString(),
            name = "ANDROID_NAVIGATION",
            arguments = mapOf(
                "intentType" to intent.intentType.name,
                "destination" to intent.destination?.rawQuery,
                "origin" to intent.origin?.rawQuery,
                "nearbyQuery" to intent.nearbyQuery,
                "avoidTolls" to intent.routeOptions.avoidTolls,
                "avoidHighways" to intent.routeOptions.avoidHighways,
                "avoidFerries" to intent.routeOptions.avoidFerries,
                "travelMode" to intent.routeOptions.travelMode?.name
            ).filterValues { it != null } as Map<String, Any>
        )
    }

    private fun isFalsePositive(text: String): Boolean {
        if (text.startsWith("what is") || text.startsWith("explain") || text.startsWith("tell me about") || text.startsWith("how does")) {
            return true
        }
        if (text.contains("open google maps") || text.contains("open maps")) {
            return true // App launch should handle this
        }
        return false
    }

    private fun extractOptions(text: String): Pair<NavigationRouteOptions, String> {
        var cleanText = text
        var avoidTolls = false
        var avoidHighways = false
        var avoidFerries = false
        var travelMode: TravelMode? = null

        if (cleanText.contains("avoid tolls") || cleanText.contains("avoiding tolls")) {
            avoidTolls = true
            cleanText = cleanText.replace(Regex("avoid(ing)? tolls"), "")
        }
        if (cleanText.contains("avoid highways") || cleanText.contains("avoiding highways")) {
            avoidHighways = true
            cleanText = cleanText.replace(Regex("avoid(ing)? highways"), "")
        }
        if (cleanText.contains("avoid ferries") || cleanText.contains("avoiding ferries")) {
            avoidFerries = true
            cleanText = cleanText.replace(Regex("avoid(ing)? ferries"), "")
        }
        
        // Note: "fastest route" might just be a natural language filler, Google Maps defaults to fastest route usually.
        cleanText = cleanText.replace(Regex("fastest route"), "")

        // Travel mode
        if (cleanText.contains("by car") || cleanText.contains("driving")) {
            travelMode = TravelMode.DRIVING
            cleanText = cleanText.replace(Regex("(by car|driving)"), "")
        } else if (cleanText.contains("by bicycle") || cleanText.contains("on bicycle") || cleanText.contains("bicycling")) {
            travelMode = TravelMode.BICYCLING
            cleanText = cleanText.replace(Regex("(by bicycle|on bicycle|bicycling)"), "")
        } else if (cleanText.contains("walk to") || cleanText.contains("walking directions to") || cleanText.contains("on foot") || cleanText.contains("by walking")) {
            travelMode = TravelMode.WALKING
            cleanText = cleanText.replace("walk to", "navigate to")
            cleanText = cleanText.replace(Regex("(walking directions to)"), "navigate to")
            cleanText = cleanText.replace(Regex("(on foot|by walking)"), "")
        } else if (cleanText.contains("take public transport to") || cleanText.contains("by bus") || cleanText.contains("by train") || cleanText.contains("transit")) {
            travelMode = TravelMode.TRANSIT
            cleanText = cleanText.replace(Regex("(take public transport to)"), "navigate to")
            cleanText = cleanText.replace(Regex("(by bus|by train|transit)"), "")
        }

        val options = NavigationRouteOptions(avoidTolls, avoidHighways, avoidFerries, travelMode)
        return Pair(options, cleanText.replace(Regex("\\s+"), " ").trim())
    }

    private fun parseFromTo(text: String): Pair<NavigationDestination, NavigationDestination>? {
        val regex = Regex("""^(?:directions|navigate|how do i get) from (.+?) to (.+)$""")
        val match = regex.find(text) ?: return null
        return Pair(NavigationDestination(rawQuery = match.groupValues[1].trim()), NavigationDestination(rawQuery = match.groupValues[2].trim()))
    }

    private fun parseEta(text: String): NavigationDestination? {
        val patterns = listOf(
            Regex("""^how long (?:will it take )?(?:to reach|to get to|to) (.+)$"""),
            Regex("""^how much time to reach (.+)$"""),
            Regex("""^eta to (.+)$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return NavigationDestination(rawQuery = m.groupValues[1].trim())
        }
        return null
    }

    private fun parseDistance(text: String): NavigationDestination? {
        val patterns = listOf(
            Regex("""^how far is (.+?)(?: from here)?$"""),
            Regex("""^(?:what is the )?distance to (.+)$"""),
            Regex("""^distance between here and (.+)$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return NavigationDestination(rawQuery = m.groupValues[1].trim())
        }
        return null
    }

    private fun parseNearby(text: String): String? {
        val patterns = listOf(
            Regex("""^find (?:the )?(?:nearest|closest) (.+)$"""),
            Regex("""^find (.+?) (?:near me|nearby|around me)$"""),
            Regex("""^(?:show|search for) (.+?) (?:near me|nearby|around me)$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return m.groupValues[1].trim()
        }
        return null
    }

    private fun parseNavigate(text: String): NavigationDestination? {
        if (text == "take me there") return NavigationDestination(rawQuery = "there")

        val patterns = listOf(
            Regex("""^(?:navigate to|go to|take me to|drive to|route me to|directions to|show directions to|how do i get to|how can i reach) (.+)$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return NavigationDestination(rawQuery = m.groupValues[1].trim())
        }
        return null
    }

    private fun parseSearch(text: String): NavigationDestination? {
        val patterns = listOf(
            Regex("""^(?:find|search for|look for|where is|locate|show me) (.+)$""")
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return NavigationDestination(rawQuery = m.groupValues[1].trim())
        }
        return null
    }
}
