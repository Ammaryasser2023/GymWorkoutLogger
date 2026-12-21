package com.example.gymworkoutlogger.util

import java.util.Locale

/**
 * Utility functions for workout calculations and formatting.
 */
object WorkoutUtils {

    /**
     * Formats elapsed seconds into HH:MM:SS or MM:SS format.
     */
    fun formatElapsedTime(seconds: Long): String {
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
        }
    }

    /**
     * Estimates One-Rep Max (1RM) using the Brzycki formula: Weight / (1.0278 - (0.0278 * Reps))
     */
    fun estimateOneRepMax(weightKg: Double, reps: Int): Double {
        if (reps <= 0 || weightKg <= 0.0) return 0.0
        if (reps == 1) return weightKg
        return weightKg / (1.0278 - (0.0278 * reps.coerceAtMost(36)))
    }
}
