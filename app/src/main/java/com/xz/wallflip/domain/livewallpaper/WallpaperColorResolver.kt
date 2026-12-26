package com.xz.wallflip.domain.livewallpaper

import android.app.WallpaperColors
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 根据当前渲染出的壁纸位图计算 [WallpaperColors]，供动态壁纸引擎上报系统。
 *
 * 澎湃 OS 4 等系统不再从第三方动态壁纸文件提取颜色，而是完全依赖
 * `WallpaperService.Engine.onComputeColors()` / `notifyColorsChanged()` 提供的
 * WallpaperColors 决定锁屏时钟与桌面图标/文字使用黑色还是白色。
 *
 * 采样区域按文字位置区分：
 * - 锁屏：时钟位于屏幕顶部，取顶部 0~42%；
 * - 桌面：状态栏与图标文字分布在整个屏幕，取整张壁纸。
 */
object WallpaperColorResolver {
    private const val TAG = "WallpaperColorResolver"
    private const val SAMPLE_MAX_DIMENSION = 64

    // 线性亮度阈值：0.22 ≈ sRGB 0.51(#828282)，接近黑白文字对比度相等的临界点。
    // 相比 AOSP 默认的 0.70 更贴合浅色渐变壁纸，避免浅色壁纸仍被判为白字。
    private const val DARK_TEXT_LUMINANCE = 0.22f
    private const val DARK_THEME_LUMINANCE = 0.22f
    // 容许少量深色点缀，避免顶部局部深色元素把整体浅色壁纸误判为深色
    private const val MAX_DARK_PIXEL_RATIO = 0.20f
    private const val DARK_PIXEL_LUMINANCE = 0.05f

    internal const val HINT_DARK_TEXT = 1
    internal const val HINT_DARK_THEME = 2

    fun resolve(bitmap: Bitmap?, isLockSurface: Boolean): WallpaperColors? {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }
        var sample: Bitmap? = null
        return try {
            sample = sampleRegion(bitmap, isLockSurface)
            val palette = WallpaperColors.fromBitmap(sample)
            val primary = palette.primaryColor ?: Color.valueOf(0xFF808080.toInt())
            val secondary = palette.secondaryColor
            val tertiary = palette.tertiaryColor
            val hints = computeColorHints(sample)
            // 用公共构造函数保留 Palette 提取的主色，同时写入按文字区域亮度计算的 hints
            if (secondary != null) {
                WallpaperColors(primary, secondary, tertiary, hints)
            } else {
                WallpaperColors(primary, null, null, hints)
            }
        } catch (e: Exception) {
            Log.w(TAG, "resolve: failed to compute wallpaper colors", e)
            null
        } finally {
            if (sample != null && sample !== bitmap) {
                sample.recycle()
            }
        }
    }

    /** 取文字所在区域并降采样，避免在大图上做 Palette 计算阻塞主线程。 */
    private fun sampleRegion(bitmap: Bitmap, isLockSurface: Boolean): Bitmap {
        val h = if (isLockSurface) {
            max(1, min(bitmap.height, (bitmap.height * 0.42f).roundToInt()))
        } else {
            bitmap.height
        }
        val cropped = if (h == bitmap.height) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, h)
        }
        val scale = min(
            SAMPLE_MAX_DIMENSION.toFloat() / cropped.width,
            SAMPLE_MAX_DIMENSION.toFloat() / cropped.height
        ).coerceAtMost(1f)
        val targetW = max(1, (cropped.width * scale).roundToInt())
        val targetH = max(1, (cropped.height * scale).roundToInt())
        val scaled = if (targetW == cropped.width && targetH == cropped.height) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
        }
        if (cropped !== bitmap && cropped !== scaled) {
            cropped.recycle()
        }
        return scaled
    }

    /** 按区域平均亮度与深色像素占比给出颜色提示位（纯计算，便于单测）。 */
    internal fun hintFlags(meanLuminance: Float, darkRatio: Float): Int = when {
        meanLuminance >= DARK_TEXT_LUMINANCE && darkRatio <= MAX_DARK_PIXEL_RATIO -> HINT_DARK_TEXT
        meanLuminance < DARK_THEME_LUMINANCE -> HINT_DARK_THEME
        else -> 0
    }

    /** 根据采样区域亮度生成系统颜色提示：浅色壁纸配深色字，深色壁纸配浅色字。 */
    private fun computeColorHints(bitmap: Bitmap): Int {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        var totalLuminance = 0.0
        var darkPixels = 0
        for (argb in pixels) {
            val luminance = linearLuminance(argb)
            totalLuminance += luminance
            if (luminance < DARK_PIXEL_LUMINANCE) darkPixels++
        }
        val meanLuminance = (totalLuminance / pixels.size).toFloat()
        val darkRatio = darkPixels.toFloat() / pixels.size
        return when (hintFlags(meanLuminance, darkRatio)) {
            HINT_DARK_TEXT -> WallpaperColors.HINT_SUPPORTS_DARK_TEXT
            HINT_DARK_THEME -> WallpaperColors.HINT_SUPPORTS_DARK_THEME
            else -> 0
        }
    }

    /** sRGB -> 线性亮度，与 android.graphics.ColorUtils.calculateLuminance 一致。 */
    internal fun linearLuminance(argb: Int): Float {
        val r = srgbToLinear((argb shr 16 and 0xFF) / 255f)
        val g = srgbToLinear((argb shr 8 and 0xFF) / 255f)
        val b = srgbToLinear((argb and 0xFF) / 255f)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun srgbToLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f
        else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
}
