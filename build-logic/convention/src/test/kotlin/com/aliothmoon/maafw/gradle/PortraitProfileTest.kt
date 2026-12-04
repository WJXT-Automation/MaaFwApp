package com.aliothmoon.maafw.gradle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PortraitProfileTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun profile(width: Int, height: Int, dpi: Int = 320) = tmp.newFile().apply {
        writeText("display:\n  presets:\n    - width: $width\n      height: $height\n      dpi: $dpi\n")
    }

    @Test
    fun `portrait resources keep their authored size`() {
        val preset = profile(720, 1280).readProfile().resolutionPresets.single()
        assertEquals("720P|720|1280|320", preset.encode())
    }

    @Test
    fun `landscape resources are still accepted`() {
        val preset = profile(1280, 720).readProfile().resolutionPresets.single()
        assertEquals("720P|1280|720|320", preset.encode())
    }

    @Test
    fun `invalid portrait size and density are still rejected`() {
        assertThrows(IllegalArgumentException::class.java) { profile(0, 1280).readProfile() }
        assertThrows(IllegalArgumentException::class.java) { profile(720, 1280, 0).readProfile() }
    }
}
