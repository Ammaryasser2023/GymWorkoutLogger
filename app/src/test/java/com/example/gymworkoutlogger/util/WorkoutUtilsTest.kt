package com.example.gymworkoutlogger.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutUtilsTest {

    @Test
    fun formatElapsedTime_underOneHour() {
        val result = WorkoutUtils.formatElapsedTime(125)
        assertEquals("02:05", result)
    }

    @Test
    fun formatElapsedTime_overOneHour() {
        val result = WorkoutUtils.formatElapsedTime(3665)
        assertEquals("01:01:05", result)
    }

    @Test
    fun estimateOneRepMax_validInputs() {
        val estimated1Rm = WorkoutUtils.estimateOneRepMax(100.0, 10)
        assertEquals(133.36, estimated1Rm, 0.1)
    }

    @Test
    fun estimateOneRepMax_singleRep() {
        val estimated1Rm = WorkoutUtils.estimateOneRepMax(100.0, 1)
        assertEquals(100.0, estimated1Rm, 0.001)
    }

    @Test
    fun estimateOneRepMax_zeroOrNegative() {
        assertEquals(0.0, WorkoutUtils.estimateOneRepMax(0.0, 5), 0.001)
        assertEquals(0.0, WorkoutUtils.estimateOneRepMax(100.0, 0), 0.001)
    }
}
