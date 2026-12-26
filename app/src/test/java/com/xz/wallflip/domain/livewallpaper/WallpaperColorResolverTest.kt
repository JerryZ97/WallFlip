package com.xz.wallflip.domain.livewallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperColorResolverTest {

    @Test
    fun linearLuminance_matchesSrgbFormula() {
        assertEquals(0f, WallpaperColorResolver.linearLuminance(0xFF000000.toInt()), 0.0001f)
        assertEquals(1f, WallpaperColorResolver.linearLuminance(0xFFFFFFFF.toInt()), 0.0001f)
        // #808080 的线性亮度约 0.216，正好落在黑/白字切换阈值附近
        val gray = WallpaperColorResolver.linearLuminance(0xFF808080.toInt())
        assertTrue("gray luminance=$gray", gray in 0.21f..0.22f)
    }

    @Test
    fun hintFlags_lightWallpaper_prefersDarkText() {
        assertEquals(
            WallpaperColorResolver.HINT_DARK_TEXT,
            WallpaperColorResolver.hintFlags(0.6f, 0.02f)
        )
    }

    @Test
    fun hintFlags_darkWallpaper_prefersDarkTheme() {
        assertEquals(
            WallpaperColorResolver.HINT_DARK_THEME,
            WallpaperColorResolver.hintFlags(0.05f, 0.8f)
        )
    }

    @Test
    fun hintFlags_brightWallpaperWithLargeDarkArea_keepsWhiteText() {
        assertEquals(0, WallpaperColorResolver.hintFlags(0.6f, 0.4f))
    }
}
