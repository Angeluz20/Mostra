package com.midiacast.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeMathTest {
    @Test
    fun `percent and index convert within bounds`() {
        assertEquals(17, volumePercent(17, 100))
        assertEquals(47, volumePercent(7, 15))
        assertEquals(7, volumeIndex(47, 15))
        assertEquals(15, volumeIndex(400, 15))
        assertEquals(0, volumeIndex(-5, 15))
        assertEquals(0, volumePercent(3, 0))
    }

    @Test
    fun `a step moves a twentieth of the range and at least one`() {
        assertEquals(22, volumeStepped(17, 1, 100))
        assertEquals(12, volumeStepped(17, -1, 100))
        assertEquals(8, volumeStepped(7, 1, 15))
        assertEquals(22, volumeStepped(17, 50, 100))
        assertEquals(0, volumeStepped(2, -1, 100))
        assertEquals(100, volumeStepped(98, 1, 100))
    }
}
