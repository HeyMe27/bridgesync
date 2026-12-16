package com.bridgesync.watch.domain.model

/**
 * Navigation state for BridgeMaps
 */
data class NavigationState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val sessionId: Long = 0L,
    val currentStep: NavigationStep? = null,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val distanceToNextTurn: Int = 0,        // meters
    val remainingDistance: Int = 0,          // meters
    val remainingTimeSeconds: Int = 0,       // seconds
    val progressPercent: Int = 0,            // 0-100
    val allSteps: List<NavigationStep> = emptyList()
) {
    val etaText: String get() {
        val minutes = remainingTimeSeconds / 60
        return when {
            minutes < 1 -> "<1 min"
            minutes < 60 -> "$minutes min"
            else -> {
                val hours = minutes / 60
                val mins = minutes % 60
                "${hours}h ${mins}m"
            }
        }
    }
    
    val remainingDistanceText: String get() {
        return when {
            remainingDistance < 1000 -> "$remainingDistance m"
            else -> String.format("%.1f km", remainingDistance / 1000.0)
        }
    }
    
    val distanceToNextTurnText: String get() {
        return when {
            distanceToNextTurn < 1000 -> "$distanceToNextTurn m"
            else -> String.format("%.1f km", distanceToNextTurn / 1000.0)
        }
    }
}

/**
 * A single navigation step/instruction
 */
data class NavigationStep(
    val direction: TurnDirection,
    val distanceMeters: Int,
    val instruction: String,
    val streetName: String? = null
)

/**
 * Turn direction with associated icon
 */
enum class TurnDirection(val displayName: String) {
    STRAIGHT("Continue straight"),
    SLIGHT_RIGHT("Slight right"),
    RIGHT("Turn right"),
    SHARP_RIGHT("Sharp right"),
    U_TURN_RIGHT("U-turn right"),
    U_TURN_LEFT("U-turn left"),
    SHARP_LEFT("Sharp left"),
    LEFT("Turn left"),
    SLIGHT_LEFT("Slight left"),
    ARRIVE("Arrive"),
    ROUNDABOUT("Roundabout"),
    UNKNOWN("Continue");
    
    companion object {
        fun fromByte(value: Byte): TurnDirection {
            return when (value.toInt()) {
                0 -> STRAIGHT
                1 -> SLIGHT_RIGHT
                2 -> RIGHT
                3 -> SHARP_RIGHT
                4 -> U_TURN_RIGHT
                5 -> U_TURN_LEFT
                6 -> SHARP_LEFT
                7 -> LEFT
                8 -> SLIGHT_LEFT
                9 -> ARRIVE
                10 -> ROUNDABOUT
                else -> UNKNOWN
            }
        }
    }
}
