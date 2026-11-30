package com.example

import com.example.model.FpsOption
import com.example.model.MirroringSettings
import com.example.model.ResolutionOption
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `formatDuration formats seconds and hours correctly`() {
        assertEquals("00:05", formatDuration(5))
        assertEquals("02:15", formatDuration(135))
        assertEquals("01:01:01", formatDuration(3661))
    }

    @Test
    fun `formatBytes formats KB and MB cleanly`() {
        assertEquals("0 KB", formatBytes(0))
        assertEquals("512 KB", formatBytes(512 * 1024))
        assertEquals("2.0 MB", formatBytes(2 * 1024 * 1024))
    }

    @Test
    fun `default mirroring settings match high quality low latency baseline`() {
        val settings = MirroringSettings()
        assertEquals(ResolutionOption.RES_1080P, settings.resolution)
        assertEquals(FpsOption.FPS_60, settings.fps)
        assertTrue(settings.lowLatencyMode)
        assertTrue(settings.autoStopOnDisconnect)
        assertTrue(settings.autoReconnect)
    }
}
