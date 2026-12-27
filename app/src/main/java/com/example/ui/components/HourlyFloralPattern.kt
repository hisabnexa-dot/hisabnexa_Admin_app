package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class FloralMode(val key: String) {
    AUTO("auto"),
    CUSTOM("custom"),
    OFF("off");

    companion object {
        fun fromKey(raw: String?, fallbackEnabled: Boolean = true): FloralMode = when (raw?.lowercase()) {
            "auto" -> AUTO
            "custom" -> CUSTOM
            "off" -> OFF
            else -> if (fallbackEnabled) AUTO else OFF
        }
    }
}

enum class FloralPetalStyle {
    TEARDROP,
    PATULI_ROUND,
    LOTUS_POINTED,
    DOUBLE_LAYER,
    HEART_NOTCH,
    DIAMOND_PETAL,
    SCALLOP_BLOOM,
    PINWHEEL
}

enum class FloralAccentLayout {
    QUAD_FRAME,
    CORNER_BLOOMS,
    DIAGONAL_TWINS,
    CENTER_MANDALA,
    RIBBON_CLUSTER,
    RADIAL_RING
}

enum class FloralCardFrameStyle(val labelBn: String, val labelEn: String) {
    FULL_ROUNDED("পদ্ম পাপড়ি ফ্রেম", "Lotus Petal"),
    DIAGONAL_LEAF("২ কর্নার পাতা (বাম-ডান)", "2-Corner Leaf"),
    REVERSE_DIAGONAL("২ কর্নার পাতা (বিপরীত)", "Reverse Leaf"),
    TOP_ARCH("মুকুট ফুল আর্চ (উপর)", "Top Crown Arch"),
    BOTTOM_ARCH("মুকুট ফুল আর্চ (নিচ)", "Bottom Crown Arch"),
    SINGLE_HERO_CORNER("গোলাপ পাপড়ি কর্নার", "Rose Petal Corner"),
    SCALLOP_LACE("জিরি জিরি ফুল বর্ডার", "Scallop Lace"),
    FLORAL_FILIGREE("চতুর্দিক ফুল খাঁজ", "Quatrefoil Bloom")
}

data class HourlyFloralSpec(
    val hour: Int,
    val nameBn: String,
    val nameEn: String,
    val petalCount: Int,
    val secondaryPetalCount: Int,
    val petalStyle: FloralPetalStyle,
    val secondaryStyle: FloralPetalStyle,
    val rotationDeg: Float,
    val layerCount: Int,
    val layout: FloralAccentLayout,
    val scaleFactor: Float,
    val frameStyle: FloralCardFrameStyle
)

val HOURLY_FLORAL_SPECS: List<HourlyFloralSpec> = listOf(
    HourlyFloralSpec(0, "নিশি পদ্ম", "Midnight Lotus", 4, 8, FloralPetalStyle.LOTUS_POINTED, FloralPetalStyle.TEARDROP, 0f, 3, FloralAccentLayout.QUAD_FRAME, 1.00f, FloralCardFrameStyle.SCALLOP_LACE),
    HourlyFloralSpec(1, "চাঁদনী পাটুলি", "Moonlit Patuli", 5, 4, FloralPetalStyle.PATULI_ROUND, FloralPetalStyle.DIAMOND_PETAL, 18f, 3, FloralAccentLayout.CORNER_BLOOMS, 0.96f, FloralCardFrameStyle.DIAGONAL_LEAF),
    HourlyFloralSpec(2, "রজনীগন্ধা ৪-পাপড়ি", "Night Bloom", 4, 5, FloralPetalStyle.DOUBLE_LAYER, FloralPetalStyle.PATULI_ROUND, 45f, 4, FloralAccentLayout.CENTER_MANDALA, 1.04f, FloralCardFrameStyle.FULL_ROUNDED),
    HourlyFloralSpec(3, "নীরব বেলী", "Calm Jasmine", 5, 5, FloralPetalStyle.HEART_NOTCH, FloralPetalStyle.TEARDROP, 12f, 3, FloralAccentLayout.DIAGONAL_TWINS, 0.94f, FloralCardFrameStyle.FLORAL_FILIGREE),
    HourlyFloralSpec(4, "ভোরের শিউলি", "Dawn Shiuli", 6, 4, FloralPetalStyle.SCALLOP_BLOOM, FloralPetalStyle.LOTUS_POINTED, 30f, 3, FloralAccentLayout.QUAD_FRAME, 0.98f, FloralCardFrameStyle.TOP_ARCH),
    HourlyFloralSpec(5, "উষা কমল", "Early Kamal", 4, 6, FloralPetalStyle.PATULI_ROUND, FloralPetalStyle.SCALLOP_BLOOM, 22f, 4, FloralAccentLayout.RADIAL_RING, 1.02f, FloralCardFrameStyle.SINGLE_HERO_CORNER),
    HourlyFloralSpec(6, "প্রভাতী পাটুলি", "Morning Patuli", 5, 4, FloralPetalStyle.TEARDROP, FloralPetalStyle.PATULI_ROUND, 0f, 3, FloralAccentLayout.CORNER_BLOOMS, 1.00f, FloralCardFrameStyle.REVERSE_DIAGONAL),
    HourlyFloralSpec(7, "সকালের বকুল", "Bakul Blossom", 4, 8, FloralPetalStyle.DIAMOND_PETAL, FloralPetalStyle.HEART_NOTCH, 45f, 4, FloralAccentLayout.RIBBON_CLUSTER, 0.95f, FloralCardFrameStyle.SCALLOP_LACE),
    HourlyFloralSpec(8, "রোদ্দুর শাপলা", "Sunlit Shapla", 5, 5, FloralPetalStyle.LOTUS_POINTED, FloralPetalStyle.DOUBLE_LAYER, 15f, 3, FloralAccentLayout.QUAD_FRAME, 1.05f, FloralCardFrameStyle.BOTTOM_ARCH),
    HourlyFloralSpec(9, "সুবাসিনী ৪-পাতা", "Fragrant Clover", 4, 4, FloralPetalStyle.HEART_NOTCH, FloralPetalStyle.SCALLOP_BLOOM, 0f, 3, FloralAccentLayout.CENTER_MANDALA, 1.00f, FloralCardFrameStyle.DIAGONAL_LEAF),
    HourlyFloralSpec(10, "কামিনী মণ্ডল", "Kamini Mandala", 5, 6, FloralPetalStyle.DOUBLE_LAYER, FloralPetalStyle.TEARDROP, 36f, 4, FloralAccentLayout.RADIAL_RING, 1.02f, FloralCardFrameStyle.FLORAL_FILIGREE),
    HourlyFloralSpec(11, "টগর ৫-পাপড়ি", "Tagar Star", 5, 4, FloralPetalStyle.PINWHEEL, FloralPetalStyle.PATULI_ROUND, 10f, 3, FloralAccentLayout.DIAGONAL_TWINS, 0.97f, FloralCardFrameStyle.SINGLE_HERO_CORNER),
    HourlyFloralSpec(12, "মধ্যাহ্ন পদ্ম", "Noon Padma", 4, 8, FloralPetalStyle.PATULI_ROUND, FloralPetalStyle.LOTUS_POINTED, 45f, 4, FloralAccentLayout.QUAD_FRAME, 1.06f, FloralCardFrameStyle.SCALLOP_LACE),
    HourlyFloralSpec(13, "জুঁই লেয়ার", "Jasmine Layers", 5, 5, FloralPetalStyle.SCALLOP_BLOOM, FloralPetalStyle.DIAMOND_PETAL, 20f, 3, FloralAccentLayout.RIBBON_CLUSTER, 0.96f, FloralCardFrameStyle.REVERSE_DIAGONAL),
    HourlyFloralSpec(14, "দুপুরের হাসনাহেনা", "Daylight Bloom", 4, 5, FloralPetalStyle.TEARDROP, FloralPetalStyle.DOUBLE_LAYER, 28f, 3, FloralAccentLayout.CORNER_BLOOMS, 1.00f, FloralCardFrameStyle.TOP_ARCH),
    HourlyFloralSpec(15, "অপরাহ্ণ পাটুলি", "Afternoon Patuli", 5, 4, FloralPetalStyle.HEART_NOTCH, FloralPetalStyle.LOTUS_POINTED, 54f, 4, FloralAccentLayout.CENTER_MANDALA, 1.03f, FloralCardFrameStyle.FLORAL_FILIGREE),
    HourlyFloralSpec(16, "সোনালী কদম", "Golden Kadam", 6, 4, FloralPetalStyle.PATULI_ROUND, FloralPetalStyle.PINWHEEL, 15f, 3, FloralAccentLayout.QUAD_FRAME, 0.98f, FloralCardFrameStyle.FULL_ROUNDED),
    HourlyFloralSpec(17, "বিকেলের গোলাপ", "Evening Rose", 5, 5, FloralPetalStyle.DOUBLE_LAYER, FloralPetalStyle.HEART_NOTCH, 32f, 4, FloralAccentLayout.RADIAL_RING, 1.02f, FloralCardFrameStyle.DIAGONAL_LEAF),
    HourlyFloralSpec(18, "সন্ধ্যামালতী", "Sandhya Malati", 4, 6, FloralPetalStyle.LOTUS_POINTED, FloralPetalStyle.SCALLOP_BLOOM, 45f, 3, FloralAccentLayout.DIAGONAL_TWINS, 1.00f, FloralCardFrameStyle.SCALLOP_LACE),
    HourlyFloralSpec(19, "গোধূলি পাটুলি", "Twilight Patuli", 5, 4, FloralPetalStyle.DIAMOND_PETAL, FloralPetalStyle.PATULI_ROUND, 9f, 3, FloralAccentLayout.RIBBON_CLUSTER, 0.95f, FloralCardFrameStyle.BOTTOM_ARCH),
    HourlyFloralSpec(20, "তারকা ৪-পাপড়ি", "Starlight Quatrefoil", 4, 8, FloralPetalStyle.SCALLOP_BLOOM, FloralPetalStyle.TEARDROP, 0f, 4, FloralAccentLayout.QUAD_FRAME, 1.04f, FloralCardFrameStyle.FLORAL_FILIGREE),
    HourlyFloralSpec(21, "নীহারিকা ব্লুম", "Nebula Blossom", 5, 5, FloralPetalStyle.PINWHEEL, FloralPetalStyle.DOUBLE_LAYER, 24f, 3, FloralAccentLayout.CORNER_BLOOMS, 0.99f, FloralCardFrameStyle.SINGLE_HERO_CORNER),
    HourlyFloralSpec(22, "জ্যোৎস্না পদ্ম", "Moonbeam Padma", 4, 5, FloralPetalStyle.DOUBLE_LAYER, FloralPetalStyle.HEART_NOTCH, 45f, 4, FloralAccentLayout.CENTER_MANDALA, 1.02f, FloralCardFrameStyle.REVERSE_DIAGONAL),
    HourlyFloralSpec(23, "শান্ত রজনী", "Serene Night", 5, 4, FloralPetalStyle.PATULI_ROUND, FloralPetalStyle.DIAMOND_PETAL, 36f, 3, FloralAccentLayout.RADIAL_RING, 0.97f, FloralCardFrameStyle.TOP_ARCH)
)

fun floralSpecForHour(hourOfDay: Int): HourlyFloralSpec {
    val safeIndex = ((hourOfDay % 24) + 24) % 24
    return HOURLY_FLORAL_SPECS[safeIndex]
}

fun resolveActiveFloralIndex(
    mode: FloralMode,
    customIndex: Int,
    currentHour: Int
): Int = when (mode) {
    FloralMode.AUTO -> ((currentHour % 24) + 24) % 24
    FloralMode.CUSTOM -> ((customIndex % 24) + 24) % 24
    FloralMode.OFF -> ((currentHour % 24) + 24) % 24
}

/**
 * Returns the card shape corresponding to the active floral theme's frame style:
 * supports full rounded, 2-diagonal rounded (leaf), top/bottom arch, 1 hero rounded corner,
 * and delicate scalloped lace ("জিরি জিরি ফুল") borders wrapping all 4 edges.
 */
fun floralCardShape(
    enabled: Boolean,
    themeIndex: Int,
    isMiniPreview: Boolean = false
): Shape {
    if (!enabled) {
        return RoundedCornerShape(if (isMiniPreview) 10.dp else 20.dp)
    }
    val spec = floralSpecForHour(themeIndex)
    return when (spec.frameStyle) {
        FloralCardFrameStyle.FULL_ROUNDED -> buildLotusPetalCardShape(isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.DIAGONAL_LEAF -> buildDiagonalBloomLeafShape(reverse = false, isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.REVERSE_DIAGONAL -> buildDiagonalBloomLeafShape(reverse = true, isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.TOP_ARCH -> buildPetalArchShape(topArch = true, isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.BOTTOM_ARCH -> buildPetalArchShape(topArch = false, isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.SINGLE_HERO_CORNER -> buildRoseCornerWaveShape(isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.SCALLOP_LACE -> buildScallopedCardShape(isMiniPreview = isMiniPreview)
        FloralCardFrameStyle.FLORAL_FILIGREE -> buildQuatrefoilBlossomShape(isMiniPreview = isMiniPreview)
    }
}

private fun buildScallopedCardShape(isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val bump = (if (isMiniPreview) 4.2f else 9.0f) * (min(w, h) / (if (isMiniPreview) 60f else 220f)).coerceIn(0.75f, 1.35f)
    val pitchTarget = if (isMiniPreview) 10.5f else 26f

    val topCount = ((w - bump * 2f) / pitchTarget).roundToInt().coerceIn(5, 30)
    val sideCount = ((h - bump * 2f) / pitchTarget).roundToInt().coerceIn(4, 20)
    val dx = (w - bump * 2f) / topCount
    val dy = (h - bump * 2f) / sideCount

    moveTo(bump, bump)
    for (i in 0 until topCount) {
        val x1 = bump + i * dx
        quadraticTo(x1 + dx * 0.5f, bump - bump * 1.15f, x1 + dx, bump)
    }
    for (i in 0 until sideCount) {
        val y1 = bump + i * dy
        quadraticTo(w - bump + bump * 1.15f, y1 + dy * 0.5f, w - bump, y1 + dy)
    }
    for (i in topCount downTo 1) {
        val x1 = bump + i * dx
        quadraticTo(x1 - dx * 0.5f, h - bump + bump * 1.15f, x1 - dx, h - bump)
    }
    for (i in sideCount downTo 1) {
        val y1 = bump + i * dy
        quadraticTo(bump - bump * 1.15f, y1 - dy * 0.5f, bump, y1 - dy)
    }
    close()
}

private fun buildQuatrefoilBlossomShape(isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val notch = min(w, h) * (if (isMiniPreview) 0.16f else 0.088f)
    val arch = if (isMiniPreview) 3.4f else 8.0f

    moveTo(notch, arch)
    // Top gently blooming twin-lobe crest
    cubicTo(w * 0.28f, -arch * 0.25f, w * 0.38f, arch * 1.35f, w * 0.50f, arch * 0.25f)
    cubicTo(w * 0.62f, arch * 1.35f, w * 0.72f, -arch * 0.25f, w - notch, arch)
    // Top-right scalloped petal notch
    quadraticTo(w - notch * 0.42f, notch * 0.42f, w - arch, notch)
    // Right bowed petal edge
    quadraticTo(w + arch * 0.45f, h * 0.50f, w - arch, h - notch)
    // Bottom-right scalloped petal notch
    quadraticTo(w - notch * 0.42f, h - notch * 0.42f, w - notch, h - arch)
    // Bottom twin-lobe crest
    cubicTo(w * 0.72f, h + arch * 0.25f, w * 0.62f, h - arch * 1.35f, w * 0.50f, h - arch * 0.25f)
    cubicTo(w * 0.38f, h - arch * 1.35f, w * 0.28f, h + arch * 0.25f, notch, h - arch)
    // Bottom-left petal notch
    quadraticTo(notch * 0.42f, h - notch * 0.42f, arch, h - notch)
    // Left bowed petal edge
    quadraticTo(-arch * 0.45f, h * 0.50f, arch, notch)
    // Top-left petal notch
    quadraticTo(notch * 0.42f, notch * 0.42f, notch, arch)
    close()
}

private fun buildLotusPetalCardShape(isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val corner = min(w, h) * (if (isMiniPreview) 0.20f else 0.105f)
    val crown = if (isMiniPreview) 3.8f else 9.0f

    moveTo(corner, crown)
    // Soft lotus triple-petal wave along top
    quadraticTo(w * 0.25f, -crown * 0.35f, w * 0.38f, crown * 0.6f)
    quadraticTo(w * 0.50f, -crown * 0.45f, w * 0.62f, crown * 0.6f)
    quadraticTo(w * 0.75f, -crown * 0.35f, w - corner, crown)
    // Top-right lotus corner
    cubicTo(w - corner * 0.1f, crown, w, corner * 0.3f, w - crown * 0.65f, corner * 1.15f)
    // Right gentle blossom swell
    quadraticTo(w + crown * 0.4f, h * 0.50f, w - crown * 0.65f, h - corner * 1.15f)
    // Bottom-right lotus corner
    cubicTo(w, h - corner * 0.3f, w - corner * 0.1f, h - crown, w - corner, h - crown)
    // Bottom triple-petal wave
    quadraticTo(w * 0.75f, h + crown * 0.35f, w * 0.62f, h - crown * 0.6f)
    quadraticTo(w * 0.50f, h + crown * 0.45f, w * 0.38f, h - crown * 0.6f)
    quadraticTo(w * 0.25f, h + crown * 0.35f, corner, h - crown)
    // Bottom-left lotus corner
    cubicTo(corner * 0.1f, h - crown, 0f, h - corner * 0.3f, crown * 0.65f, h - corner * 1.15f)
    // Left gentle swell
    quadraticTo(-crown * 0.4f, h * 0.50f, crown * 0.65f, corner * 1.15f)
    // Top-left lotus corner
    cubicTo(0f, corner * 0.3f, corner * 0.1f, crown, corner, crown)
    close()
}

private fun buildDiagonalBloomLeafShape(reverse: Boolean, isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val big = min(w, h) * (if (isMiniPreview) 0.42f else 0.24f)
    val tip = if (isMiniPreview) 4f else 10f
    val swell = if (isMiniPreview) 3.0f else 6.5f

    if (!reverse) {
        moveTo(big, 0f)
        quadraticTo(w * 0.66f, -swell * 0.4f, w - tip, tip * 0.4f)
        quadraticTo(w - tip * 0.15f, tip * 0.15f, w, tip)
        quadraticTo(w + swell * 0.5f, h * 0.52f, w, h - big)
        cubicTo(w, h - big * 0.28f, w - big * 0.28f, h, w - big, h)
        quadraticTo(w * 0.34f, h + swell * 0.4f, tip, h - tip * 0.4f)
        quadraticTo(tip * 0.15f, h - tip * 0.15f, 0f, h - tip)
        quadraticTo(-swell * 0.5f, h * 0.48f, 0f, big)
        cubicTo(0f, big * 0.28f, big * 0.28f, 0f, big, 0f)
    } else {
        moveTo(tip, tip * 0.4f)
        quadraticTo(w * 0.34f, -swell * 0.4f, w - big, 0f)
        cubicTo(w - big * 0.28f, 0f, w, big * 0.28f, w, big)
        quadraticTo(w + swell * 0.5f, h * 0.48f, w, h - tip)
        quadraticTo(w - tip * 0.15f, h - tip * 0.15f, w - tip, h - tip * 0.4f)
        quadraticTo(w * 0.66f, h + swell * 0.4f, big, h)
        cubicTo(big * 0.28f, h, 0f, h - big * 0.28f, 0f, h - big)
        quadraticTo(-swell * 0.5f, h * 0.52f, 0f, tip)
        quadraticTo(tip * 0.15f, tip * 0.15f, tip, tip * 0.4f)
    }
    close()
}

private fun buildPetalArchShape(topArch: Boolean, isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val big = min(w, h) * (if (isMiniPreview) 0.36f else 0.18f)
    val base = if (isMiniPreview) 4f else 10f
    val bump = if (isMiniPreview) 2.8f else 6.0f
    val scallops = ((w - base * 2f) / (if (isMiniPreview) 11f else 28f)).roundToInt().coerceIn(4, 18)

    if (topArch) {
        moveTo(0f, big)
        cubicTo(0f, big * 0.12f, w * 0.22f, -bump * 0.45f, w * 0.50f, 0f)
        cubicTo(w * 0.78f, -bump * 0.45f, w, big * 0.12f, w, big)
        lineTo(w, h - base)
        val dx = (w - base * 2f) / scallops
        quadraticTo(w, h - bump, w - base, h - bump)
        for (i in scallops downTo 1) {
            val x1 = base + i * dx
            quadraticTo(x1 - dx * 0.5f, h + bump * 0.75f, x1 - dx, h - bump)
        }
        quadraticTo(0f, h - bump, 0f, h - base)
    } else {
        moveTo(0f, base)
        quadraticTo(0f, bump, base, bump)
        val dx = (w - base * 2f) / scallops
        for (i in 0 until scallops) {
            val x1 = base + i * dx
            quadraticTo(x1 + dx * 0.5f, -bump * 0.75f, x1 + dx, bump)
        }
        quadraticTo(w, bump, w, base)
        lineTo(w, h - big)
        cubicTo(w, h - big * 0.12f, w * 0.78f, h + bump * 0.45f, w * 0.50f, h)
        cubicTo(w * 0.22f, h + bump * 0.45f, 0f, h - big * 0.12f, 0f, h - big)
    }
    close()
}

private fun buildRoseCornerWaveShape(isMiniPreview: Boolean): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val hero = min(w, h) * (if (isMiniPreview) 0.50f else 0.28f)
    val small = if (isMiniPreview) 5f else 12f
    val wave = if (isMiniPreview) 2.5f else 5.5f

    moveTo(0f, hero)
    // Dramatic rose-petal curve on top-left
    cubicTo(0f, hero * 0.22f, hero * 0.22f, 0f, hero, 0f)
    // Soft floral wave across top edge
    quadraticTo(w * 0.55f, wave * 0.85f, w * 0.76f, 0f)
    quadraticTo(w * 0.90f, wave * 0.15f, w - small, small * 0.35f)
    quadraticTo(w, small * 0.35f, w, small)
    // Soft side arch
    quadraticTo(w - wave * 0.35f, h * 0.50f, w, h - small)
    quadraticTo(w, h, w - small, h)
    // Gentle double-petal bottom edge
    quadraticTo(w * 0.68f, h - wave * 0.9f, w * 0.42f, h)
    quadraticTo(w * 0.18f, h + wave * 0.2f, small, h)
    quadraticTo(0f, h, 0f, h - small)
    close()
}

@Composable
fun rememberCurrentHourIndex(): Int {
    var hour by remember {
        mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }
    LaunchedEffect(Unit) {
        while (true) {
            val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (nowHour != hour) {
                hour = nowHour
            }
            delay(30_000L)
        }
    }
    return hour
}

/**
 * Multi-layered tonal theme floral texture + edge trim ("জিরি জিরি ফুল ফুল" / filigree corners)
 * for Dashboard hero & merged cards, driven by any of 24 unique floral specs.
 */
fun Modifier.hourlyFloralHeroBackground(
    enabled: Boolean,
    baseColor: Color,
    deepColor: Color,
    accentColor: Color,
    hourIndex: Int,
    isHeroQuadLayout: Boolean,
    isMiniPreview: Boolean = false
): Modifier = if (!enabled) {
    this.background(baseColor)
} else {
    val spec = floralSpecForHour(hourIndex)
    this
        .drawBehind {
            val w = size.width
            val h = size.height
            val minDim = min(w, h)

            val deepShade = lerp(deepColor, Color.Black, 0.16f)
            val midShade = lerp(baseColor, deepColor, 0.42f)
            val lightTint = lerp(baseColor, accentColor, 0.34f)
            val highlightVeil = lerp(baseColor, Color.White, 0.28f)

            drawRect(
                brush = Brush.linearGradient(
                    colors = if (isHeroQuadLayout) {
                        listOf(midShade, baseColor, lerp(baseColor, deepShade, 0.35f))
                    } else {
                        listOf(lerp(baseColor, deepShade, 0.22f), baseColor, lerp(baseColor, deepShade, 0.32f))
                    },
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlightVeil.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.15f),
                    radius = minDim * 0.95f
                ),
                radius = minDim * 0.95f,
                center = Offset(w * 0.16f, h * 0.15f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(deepShade.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = minDim * 0.95f
                ),
                radius = minDim * 0.95f,
                center = Offset(w * 0.88f, h * 0.92f)
            )

            if (isHeroQuadLayout) {
                val quadCenter = Offset(w * 0.50f, h * if (isMiniPreview) 0.50f else 0.43f)
                val quadRadius = min(w * 0.46f, h * 0.48f) * spec.scaleFactor

                drawLayeredFlower(
                    center = quadCenter,
                    radius = quadRadius * 1.12f,
                    petalCount = 4,
                    style = spec.petalStyle,
                    rotationDeg = 45f,
                    fillColor = deepShade.copy(alpha = 0.22f),
                    strokeColor = Color.White.copy(alpha = 0.12f),
                    strokeWidth = if (isMiniPreview) 0.8f else 1.2f,
                    layers = 2,
                    innerDotColor = Color.Transparent
                )

                drawLayeredFlower(
                    center = quadCenter,
                    radius = quadRadius * 0.84f,
                    petalCount = spec.petalCount,
                    style = spec.secondaryStyle,
                    rotationDeg = spec.rotationDeg,
                    fillColor = lightTint.copy(alpha = 0.16f),
                    strokeColor = highlightVeil.copy(alpha = 0.16f),
                    strokeWidth = if (isMiniPreview) 0.7f else 1.0f,
                    layers = spec.layerCount.coerceIn(2, 4),
                    innerDotColor = Color.White.copy(alpha = 0.18f)
                )

                drawAccentLayoutMotifs(
                    spec = spec,
                    w = w,
                    h = h,
                    minDim = minDim,
                    deepShade = deepShade,
                    lightTint = lightTint,
                    highlightVeil = highlightVeil,
                    isHeroQuadLayout = true
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.11f),
                    radius = minDim * 0.095f,
                    center = quadCenter,
                    style = Stroke(width = if (isMiniPreview) 0.7f else 1.1f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = minDim * 0.055f,
                    center = quadCenter
                )
            } else {
                val rightCenter = Offset(w * 0.83f, h * 0.50f)
                val leftCenter = Offset(w * 0.16f, h * 0.52f)
                val mainR = h * 0.62f * spec.scaleFactor

                drawLayeredFlower(
                    center = rightCenter,
                    radius = mainR,
                    petalCount = spec.petalCount,
                    style = spec.petalStyle,
                    rotationDeg = spec.rotationDeg,
                    fillColor = deepShade.copy(alpha = 0.22f),
                    strokeColor = Color.White.copy(alpha = 0.11f),
                    strokeWidth = 1.1f,
                    layers = spec.layerCount.coerceIn(2, 4),
                    innerDotColor = Color.White.copy(alpha = 0.14f)
                )
                drawLayeredFlower(
                    center = leftCenter,
                    radius = mainR * 0.78f,
                    petalCount = 4,
                    style = spec.secondaryStyle,
                    rotationDeg = spec.rotationDeg + 22f,
                    fillColor = lightTint.copy(alpha = 0.16f),
                    strokeColor = highlightVeil.copy(alpha = 0.12f),
                    strokeWidth = 0.9f,
                    layers = 2,
                    innerDotColor = Color.White.copy(alpha = 0.11f)
                )
                drawAccentLayoutMotifs(
                    spec = spec,
                    w = w,
                    h = h,
                    minDim = minDim,
                    deepShade = deepShade,
                    lightTint = lightTint,
                    highlightVeil = highlightVeil,
                    isHeroQuadLayout = false
                )
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.09f), Color.Transparent, deepShade.copy(alpha = 0.18f)),
                    startY = 0f,
                    endY = h
                )
            )
        }
        .drawWithContent {
            drawContent()
            drawFloralEdgeTrim(
                spec = spec,
                isMiniPreview = isMiniPreview
            )
        }
}

private fun DrawScope.drawFloralEdgeTrim(
    spec: HourlyFloralSpec,
    isMiniPreview: Boolean
) {
    val w = size.width
    val h = size.height
    val borderStroke = Color.White.copy(alpha = if (isMiniPreview) 0.34f else 0.24f)
    val dotColor = Color.White.copy(alpha = if (isMiniPreview) 0.42f else 0.30f)

    when (spec.frameStyle) {
        FloralCardFrameStyle.SCALLOP_LACE -> {
            // Subtle inner dashed/beaded floral lace ring following all four scalloped edges
            val inset = if (isMiniPreview) 5f else 11f
            val step = if (isMiniPreview) 8f else 18f
            val dotR = if (isMiniPreview) 1.0f else 1.8f

            var x = inset
            while (x <= w - inset) {
                drawCircle(dotColor, dotR, Offset(x, inset))
                drawCircle(dotColor, dotR, Offset(x, h - inset))
                x += step
            }
            var y = inset + step
            while (y < h - inset) {
                drawCircle(dotColor, dotR, Offset(inset, y))
                drawCircle(dotColor, dotR, Offset(w - inset, y))
                y += step
            }
            // Tiny 4-petal flowers tucked into each corner
            val cornerR = if (isMiniPreview) 4.2f else 9.5f
            listOf(
                Offset(inset + cornerR * 0.6f, inset + cornerR * 0.6f),
                Offset(w - inset - cornerR * 0.6f, inset + cornerR * 0.6f),
                Offset(inset + cornerR * 0.6f, h - inset - cornerR * 0.6f),
                Offset(w - inset - cornerR * 0.6f, h - inset - cornerR * 0.6f)
            ).forEach { c ->
                drawLayeredFlower(
                    center = c,
                    radius = cornerR,
                    petalCount = 4,
                    style = FloralPetalStyle.PATULI_ROUND,
                    rotationDeg = 45f,
                    fillColor = Color.White.copy(alpha = 0.24f),
                    strokeColor = borderStroke,
                    strokeWidth = 0.6f,
                    layers = 1,
                    innerDotColor = Color.White.copy(alpha = 0.45f)
                )
            }
        }
        FloralCardFrameStyle.FLORAL_FILIGREE -> {
            val inset = if (isMiniPreview) 3.5f else 7.5f
            val corner = if (isMiniPreview) 9f else 16f
            drawRoundRect(
                color = borderStroke,
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = if (isMiniPreview) 0.9f else 1.2f)
            )
            // Delicate mini petal clusters along top, bottom, and all 4 corners
            val blossomR = if (isMiniPreview) 4.0f else 8.8f
            val pts = if (isMiniPreview) {
                listOf(
                    Offset(inset + blossomR, inset + blossomR),
                    Offset(w - inset - blossomR, inset + blossomR),
                    Offset(inset + blossomR, h - inset - blossomR),
                    Offset(w - inset - blossomR, h - inset - blossomR)
                )
            } else {
                listOf(
                    Offset(inset + blossomR, inset + blossomR),
                    Offset(w * 0.50f, inset + 1.5f),
                    Offset(w - inset - blossomR, inset + blossomR),
                    Offset(inset + blossomR, h - inset - blossomR),
                    Offset(w * 0.50f, h - inset - 1.5f),
                    Offset(w - inset - blossomR, h - inset - blossomR)
                )
            }
            pts.forEach { c ->
                drawLayeredFlower(
                    center = c,
                    radius = blossomR,
                    petalCount = 5,
                    style = FloralPetalStyle.TEARDROP,
                    rotationDeg = spec.rotationDeg,
                    fillColor = Color.White.copy(alpha = 0.22f),
                    strokeColor = Color.White.copy(alpha = 0.30f),
                    strokeWidth = 0.55f,
                    layers = 1,
                    innerDotColor = Color.White.copy(alpha = 0.48f)
                )
            }
        }
        FloralCardFrameStyle.DIAGONAL_LEAF,
        FloralCardFrameStyle.REVERSE_DIAGONAL -> {
            // Subtle accent floral bud on the sharp corner pair
            val r = if (isMiniPreview) 4.8f else 10.5f
            val pts = if (spec.frameStyle == FloralCardFrameStyle.DIAGONAL_LEAF) {
                listOf(Offset(w - r * 1.1f, r * 1.1f), Offset(r * 1.1f, h - r * 1.1f))
            } else {
                listOf(Offset(r * 1.1f, r * 1.1f), Offset(w - r * 1.1f, h - r * 1.1f))
            }
            pts.forEach { c ->
                drawLayeredFlower(
                    center = c,
                    radius = r,
                    petalCount = 4,
                    style = FloralPetalStyle.LOTUS_POINTED,
                    rotationDeg = 45f,
                    fillColor = Color.White.copy(alpha = 0.16f),
                    strokeColor = borderStroke,
                    strokeWidth = 0.7f,
                    layers = 1,
                    innerDotColor = Color.White.copy(alpha = 0.32f)
                )
            }
        }
        FloralCardFrameStyle.SINGLE_HERO_CORNER -> {
            val r = if (isMiniPreview) 5.5f else 13f
            drawLayeredFlower(
                center = Offset(r * 1.3f, r * 1.3f),
                radius = r,
                petalCount = spec.petalCount,
                style = spec.petalStyle,
                rotationDeg = spec.rotationDeg,
                fillColor = Color.White.copy(alpha = 0.16f),
                strokeColor = borderStroke,
                strokeWidth = 0.75f,
                layers = 1,
                innerDotColor = Color.White.copy(alpha = 0.35f)
            )
        }
        FloralCardFrameStyle.TOP_ARCH,
        FloralCardFrameStyle.BOTTOM_ARCH,
        FloralCardFrameStyle.FULL_ROUNDED -> {
            // Soft inner border glow line
            val inset = if (isMiniPreview) 3f else 6f
            val corner = if (isMiniPreview) 8f else 14f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = if (isMiniPreview) 0.7f else 0.9f)
            )
        }
    }
}

private fun DrawScope.drawAccentLayoutMotifs(
    spec: HourlyFloralSpec,
    w: Float,
    h: Float,
    minDim: Float,
    deepShade: Color,
    lightTint: Color,
    highlightVeil: Color,
    isHeroQuadLayout: Boolean
) {
    val accentR = (if (isHeroQuadLayout) minDim * 0.22f else h * 0.36f) * spec.scaleFactor
    val fillDark = deepShade.copy(alpha = 0.16f)
    val fillLight = lightTint.copy(alpha = 0.12f)
    val strokeSoft = highlightVeil.copy(alpha = 0.12f)

    when (spec.layout) {
        FloralAccentLayout.QUAD_FRAME -> {
            val pts = if (isHeroQuadLayout) {
                listOf(
                    Offset(w * 0.06f, h * 0.14f),
                    Offset(w * 0.94f, h * 0.14f),
                    Offset(w * 0.06f, h * 0.88f),
                    Offset(w * 0.94f, h * 0.88f)
                )
            } else {
                listOf(Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.92f))
            }
            pts.forEachIndexed { idx, c ->
                drawLayeredFlower(
                    center = c,
                    radius = accentR * if (idx % 2 == 0) 1.0f else 0.90f,
                    petalCount = 4,
                    style = spec.secondaryStyle,
                    rotationDeg = spec.rotationDeg + idx * 15f,
                    fillColor = if (idx % 2 == 0) fillLight else fillDark,
                    strokeColor = strokeSoft,
                    strokeWidth = 0.9f,
                    layers = 2,
                    innerDotColor = Color.White.copy(alpha = 0.10f)
                )
            }
        }
        FloralAccentLayout.CORNER_BLOOMS -> {
            val pts = listOf(Offset(w * 0.02f, h * 0.94f), Offset(w * 0.98f, h * 0.06f))
            pts.forEachIndexed { idx, c ->
                drawLayeredFlower(
                    center = c,
                    radius = accentR * 1.45f,
                    petalCount = spec.petalCount,
                    style = spec.petalStyle,
                    rotationDeg = spec.rotationDeg + idx * 24f,
                    fillColor = if (idx == 0) fillDark else fillLight,
                    strokeColor = strokeSoft,
                    strokeWidth = 1.0f,
                    layers = 3,
                    innerDotColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }
        FloralAccentLayout.DIAGONAL_TWINS -> {
            val pts = listOf(Offset(w * 0.18f, h * 0.24f), Offset(w * 0.82f, h * 0.76f))
            pts.forEachIndexed { idx, c ->
                drawLayeredFlower(
                    center = c,
                    radius = accentR * 1.15f,
                    petalCount = spec.secondaryPetalCount,
                    style = spec.secondaryStyle,
                    rotationDeg = spec.rotationDeg + idx * 30f,
                    fillColor = if (idx == 0) fillLight else fillDark,
                    strokeColor = strokeSoft,
                    strokeWidth = 0.9f,
                    layers = 2,
                    innerDotColor = Color.White.copy(alpha = 0.10f)
                )
            }
        }
        FloralAccentLayout.CENTER_MANDALA -> {
            val center = Offset(w * 0.50f, h * 0.50f)
            drawLayeredFlower(
                center = center,
                radius = accentR * (if (isHeroQuadLayout) 2.2f else 1.55f),
                petalCount = 8,
                style = FloralPetalStyle.LOTUS_POINTED,
                rotationDeg = spec.rotationDeg + 22.5f,
                fillColor = fillDark.copy(alpha = 0.11f),
                strokeColor = strokeSoft.copy(alpha = 0.12f),
                strokeWidth = 0.9f,
                layers = 2,
                innerDotColor = Color.Transparent
            )
        }
        FloralAccentLayout.RIBBON_CLUSTER -> {
            val count = if (isHeroQuadLayout) 4 else 3
            for (i in 0 until count) {
                val fx = 0.12f + (0.76f / (count - 1)) * i
                val fy = if (i % 2 == 0) 0.18f else 0.82f
                drawLayeredFlower(
                    center = Offset(w * fx, h * fy),
                    radius = accentR * 0.85f,
                    petalCount = if (i % 2 == 0) 4 else 5,
                    style = spec.petalStyle,
                    rotationDeg = spec.rotationDeg + i * 20f,
                    fillColor = if (i % 2 == 0) fillLight else fillDark,
                    strokeColor = strokeSoft,
                    strokeWidth = 0.8f,
                    layers = 2,
                    innerDotColor = Color.White.copy(alpha = 0.10f)
                )
            }
        }
        FloralAccentLayout.RADIAL_RING -> {
            val ringCenter = Offset(w * 0.50f, h * 0.46f)
            val ringR = if (isHeroQuadLayout) minDim * 0.34f else h * 0.56f
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = ringR,
                center = ringCenter,
                style = Stroke(width = 1.0f)
            )
            val dotCount = spec.petalCount * 2
            for (i in 0 until dotCount) {
                val rad = Math.toRadians((i * 360.0 / dotCount) + spec.rotationDeg)
                val px = ringCenter.x + (cos(rad) * ringR).toFloat()
                val py = ringCenter.y + (sin(rad) * ringR).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 2 == 0) 0.15f else 0.09f),
                    radius = if (i % 2 == 0) 3.4f else 2.2f,
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawLayeredFlower(
    center: Offset,
    radius: Float,
    petalCount: Int,
    style: FloralPetalStyle,
    rotationDeg: Float,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float,
    layers: Int,
    innerDotColor: Color
) {
    val safePetals = petalCount.coerceIn(4, 10)
    val safeLayers = layers.coerceIn(1, 4)

    for (layer in 0 until safeLayers) {
        val factor = 1.0f - (layer * 0.24f)
        val layerR = radius * factor
        val layerRot = rotationDeg + (layer * (180f / safePetals))
        val layerFill = fillColor.copy(alpha = (fillColor.alpha * (1f + layer * 0.22f)).coerceAtMost(0.34f))
        val layerStroke = strokeColor.copy(alpha = (strokeColor.alpha * (1f + layer * 0.18f)).coerceAtMost(0.28f))

        for (i in 0 until safePetals) {
            val angle = layerRot + i * (360f / safePetals)
            rotate(degrees = angle, pivot = center) {
                val path = buildPetalPath(center, layerR, style)
                drawPath(path = path, color = layerFill)
                if (strokeWidth > 0f && layerStroke.alpha > 0.01f) {
                    drawPath(path = path, color = layerStroke, style = Stroke(width = strokeWidth))
                }
            }
        }
    }

    if (innerDotColor.alpha > 0.01f) {
        drawCircle(
            color = innerDotColor,
            radius = radius * 0.10f,
            center = center
        )
    }
}

private fun buildPetalPath(center: Offset, radius: Float, style: FloralPetalStyle): Path {
    val cx = center.x
    val cy = center.y
    val path = Path()
    when (style) {
        FloralPetalStyle.TEARDROP -> {
            val w = radius * 0.36f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w, cy - radius * 0.35f, cx - w * 0.85f, cy - radius * 0.90f, cx, cy - radius)
            path.cubicTo(cx + w * 0.85f, cy - radius * 0.90f, cx + w, cy - radius * 0.35f, cx, cy)
        }
        FloralPetalStyle.PATULI_ROUND -> {
            val w = radius * 0.48f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w, cy - radius * 0.28f, cx - w, cy - radius * 0.96f, cx, cy - radius)
            path.cubicTo(cx + w, cy - radius * 0.96f, cx + w, cy - radius * 0.28f, cx, cy)
        }
        FloralPetalStyle.LOTUS_POINTED -> {
            val w = radius * 0.32f
            path.moveTo(cx, cy)
            path.quadraticTo(cx - w * 1.15f, cy - radius * 0.55f, cx, cy - radius)
            path.quadraticTo(cx + w * 1.15f, cy - radius * 0.55f, cx, cy)
        }
        FloralPetalStyle.DOUBLE_LAYER -> {
            val w = radius * 0.44f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w * 0.7f, cy - radius * 0.3f, cx - w, cy - radius * 0.82f, cx, cy - radius * 0.98f)
            path.cubicTo(cx + w, cy - radius * 0.82f, cx + w * 0.7f, cy - radius * 0.3f, cx, cy)
        }
        FloralPetalStyle.HEART_NOTCH -> {
            val w = radius * 0.44f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w * 1.1f, cy - radius * 0.36f, cx - w * 0.85f, cy - radius * 1.05f, cx, cy - radius * 0.84f)
            path.cubicTo(cx + w * 0.85f, cy - radius * 1.05f, cx + w * 1.1f, cy - radius * 0.36f, cx, cy)
        }
        FloralPetalStyle.DIAMOND_PETAL -> {
            val w = radius * 0.30f
            path.moveTo(cx, cy)
            path.lineTo(cx - w, cy - radius * 0.52f)
            path.lineTo(cx, cy - radius)
            path.lineTo(cx + w, cy - radius * 0.52f)
        }
        FloralPetalStyle.SCALLOP_BLOOM -> {
            val w = radius * 0.42f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w, cy - radius * 0.30f, cx - w * 0.95f, cy - radius * 0.78f, cx - w * 0.25f, cy - radius * 0.92f)
            path.quadraticTo(cx, cy - radius * 1.06f, cx + w * 0.25f, cy - radius * 0.92f)
            path.cubicTo(cx + w * 0.95f, cy - radius * 0.78f, cx + w, cy - radius * 0.30f, cx, cy)
        }
        FloralPetalStyle.PINWHEEL -> {
            val w = radius * 0.38f
            path.moveTo(cx, cy)
            path.cubicTo(cx - w * 0.25f, cy - radius * 0.35f, cx - w, cy - radius * 0.72f, cx - w * 0.15f, cy - radius)
            path.cubicTo(cx + w * 0.55f, cy - radius * 0.85f, cx + w * 0.95f, cy - radius * 0.38f, cx, cy)
        }
    }
    path.close()
    return path
}

@Composable
fun FloralPatternMiniPreview(
    enabled: Boolean,
    baseColor: Color,
    deepColor: Color,
    accentColor: Color,
    hourIndex: Int,
    modifier: Modifier = Modifier
) {
    val shape = floralCardShape(enabled = enabled, themeIndex = hourIndex, isMiniPreview = true)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, if (enabled) Color.White.copy(alpha = 0.32f) else baseColor.copy(alpha = 0.3f), shape)
            .hourlyFloralHeroBackground(
                enabled = enabled,
                baseColor = baseColor,
                deepColor = deepColor,
                accentColor = accentColor,
                hourIndex = hourIndex,
                isHeroQuadLayout = true,
                isMiniPreview = true
            )
    ) {
        if (!enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(size.width * 0.22f, size.height * 0.78f),
                    end = Offset(size.width * 0.78f, size.height * 0.22f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

/**
 * Full 24-Floral-Theme Settings Selector:
 * Supports Auto (changes hourly), Custom (lock any of 24 unique flower + frame themes), and Off (clean solid).
 */
@Composable
fun FloralThemeSettingsCard(
    floralMode: FloralMode,
    selectedIndex: Int,
    currentHour: Int,
    baseColor: Color,
    deepColor: Color,
    accentColor: Color,
    isBn: Boolean,
    onSelectMode: (FloralMode) -> Unit,
    onSelectThemeIndex: (Int) -> Unit,
    floralAnimationEnabled: Boolean = true,
    onToggleAnimation: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeIdx = resolveActiveFloralIndex(floralMode, selectedIndex, currentHour)
    val activeSpec = floralSpecForHour(activeIdx)
    val isEnabled = floralMode != FloralMode.OFF

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, baseColor.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with live active preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FloralPatternMiniPreview(
                    enabled = isEnabled,
                    baseColor = baseColor,
                    deepColor = deepColor,
                    accentColor = accentColor,
                    hourIndex = activeIdx,
                    modifier = Modifier.size(54.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isBn) "২৪টি ফুল ও কার্ড ডিজাইন থিম" else "24 Floral & Frame Themes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val statusLine = when (floralMode) {
                        FloralMode.AUTO -> if (isBn) {
                            "অটো (ঘণ্টা ${activeIdx + 1}/২৪): ${activeSpec.nameBn}"
                        } else {
                            "Auto (Hr ${activeIdx + 1}/24): ${activeSpec.nameEn}"
                        }
                        FloralMode.CUSTOM -> if (isBn) {
                            "কাস্টম (#${activeIdx + 1}): ${activeSpec.nameBn}"
                        } else {
                            "Custom (#${activeIdx + 1}): ${activeSpec.nameEn}"
                        }
                        FloralMode.OFF -> if (isBn) "বন্ধ আছে (সলিড থিম কালার)" else "Off (Clean solid color)"
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = baseColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEnabled) {
                        Text(
                            text = if (isBn) "ফ্রেম: ${activeSpec.frameStyle.labelBn}" else "Frame: ${activeSpec.frameStyle.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3-Mode Selector: Auto / Custom / Off
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val modes = listOf(
                    Triple(FloralMode.AUTO, if (isBn) "অটো (২৪ ঘণ্টা)" else "Auto (24h)", Icons.Rounded.AutoAwesome),
                    Triple(FloralMode.CUSTOM, if (isBn) "কাস্টম" else "Custom", Icons.Rounded.Tune),
                    Triple(FloralMode.OFF, if (isBn) "বন্ধ" else "Off", Icons.Rounded.Block)
                )
                modes.forEach { (mode, label, icon) ->
                    val selected = floralMode == mode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) baseColor else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) baseColor else baseColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("floral_mode_${mode.key}_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) Color.White else baseColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Live Top-Bar Falling Flowers, Vines & Butterfly Animation Toggle
            if (onToggleAnimation != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, baseColor.copy(alpha = if (floralAnimationEnabled) 0.42f else 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(baseColor.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = baseColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "ফুল, লতা ও প্রজাপতি অ্যানিমেশন" else "Falling Flowers & Butterfly",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBn) {
                                        "উপরের বার থেকে ফুল-পাতা পড়া ও রঙিন প্রজাপতি"
                                    } else {
                                        "Seasonal petals, sprouting vines & single butterfly"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = floralAnimationEnabled,
                            onCheckedChange = onToggleAnimation,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = baseColor
                            ),
                            modifier = Modifier.testTag("floral_animation_toggle_switch")
                        )
                    }
                }
            }

            // 24-Theme Live Preview Gallery (scrollable)
            Text(
                text = if (isBn) "২৪টি ফ্লাওয়ার ও কর্নার ডিজাইন (যেকোনো একটি বেছে নিতে ট্যাপ করুন):" else "24 Floral & Corner Designs (tap any to apply):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HOURLY_FLORAL_SPECS, key = { it.hour }) { spec ->
                    val isSelectedTile = isEnabled && activeIdx == spec.hour
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(78.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectThemeIndex(spec.hour) }
                            .background(
                                if (isSelectedTile) baseColor.copy(alpha = 0.14f)
                                else Color.Transparent
                            )
                            .border(
                                width = if (isSelectedTile) 1.5.dp else 0.7.dp,
                                color = if (isSelectedTile) baseColor else baseColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(6.dp)
                            .testTag("floral_theme_tile_${spec.hour}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.18f)
                        ) {
                            FloralPatternMiniPreview(
                                enabled = true,
                                baseColor = baseColor,
                                deepColor = deepColor,
                                accentColor = accentColor,
                                hourIndex = spec.hour,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isSelectedTile) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = baseColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.36f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(3.dp)
                            ) {
                                Text(
                                    text = "${spec.hour + 1}",
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) spec.nameBn else spec.nameEn,
                            fontSize = 10.sp,
                            fontWeight = if (isSelectedTile) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelectedTile) baseColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isBn) spec.frameStyle.labelBn else spec.frameStyle.labelEn,
                            fontSize = 8.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
