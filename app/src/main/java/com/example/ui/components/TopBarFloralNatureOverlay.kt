package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private enum class VineBloomKind {
    SWEET_PUMPKIN,   // মিষ্টি কুমড়া: bright golden-yellow blossom -> ribbed deep-orange sweet pumpkin
    PUMPKIN,         // কুমড়া: yellow-orange blossom -> plump amber pumpkin
    BOTTLE_GOURD,    // লাউ: creamy-white blossom -> teardrop pale-green bottle gourd
    ASH_GOURD,       // চাল কুমড়া: pale cream-yellow blossom -> frosted lime-white oblong ash gourd
    PURPLE_VINE,     // বেগুনী লতা ফুল
    RED_VINE,        // লাল লতা ফুল
    YELLOW_VINE,     // হলুদ লতা ফুল
    WHITE_JASMINE    // সাদা ফুল
}

private data class BloomNodeSpec(
    val tAlongVine: Float,      // 0.25 .. 1.0 along the vine
    val sideOffsetDp: Float,    // tiny horizontal offset from stem
    val maxRadiusDp: Float,
    val kind: VineBloomKind,
    val cycleDurationSec: Float,
    val cycleOffsetSec: Float,
    val fallDistanceDp: Float
)

private data class HangingVineSpec(
    val xFraction: Float,
    val lengthDp: Float,
    val curveDir: Float,
    val curveAmpDp: Float,
    val swayPhase: Float,
    val swayFreq: Float,
    val leafPairs: Int,
    val blooms: List<BloomNodeSpec>
)

private data class ButterflyPalette(
    val primary: Color,
    val secondary: Color,
    val outline: Color,
    val spot: Color
)

private data class BirdPalette(
    val back: Color,
    val wing: Color,
    val belly: Color,
    val beak: Color,
    val cheek: Color
)

private val BUTTERFLY_PALETTES = listOf(
    ButterflyPalette(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFFE0F2FE)),
    ButterflyPalette(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF881337), Color(0xFFFFE4E6)),
    ButterflyPalette(Color(0xFFC084FC), Color(0xFF7E22CE), Color(0xFF4C1D95), Color(0xFFF3E8FF)),
    ButterflyPalette(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFF78350F), Color(0xFFFEF3C7)),
    ButterflyPalette(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B), Color(0xFFD1FAE5)),
    ButterflyPalette(Color(0xFFFB923C), Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFFFEDD5))
)

private val BIRD_PALETTES = listOf(
    BirdPalette(Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFFFDE68A), Color(0xFFF97316), Color(0xFFFB7185)), // Blue-Gold Sunbird
    BirdPalette(Color(0xFF16A34A), Color(0xFF15803D), Color(0xFFFEF08A), Color(0xFFEA580C), Color(0xFFF43F5E)), // Green-Yellow Bulbul
    BirdPalette(Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFFFED7AA), Color(0xFFF59E0B), Color(0xFF38BDF8))  // Violet Songbird
)

private fun VineBloomKind.hasFruit(): Boolean =
    this == VineBloomKind.SWEET_PUMPKIN ||
        this == VineBloomKind.PUMPKIN ||
        this == VineBloomKind.BOTTLE_GOURD ||
        this == VineBloomKind.ASH_GOURD

private fun VineBloomKind.primaryColor(): Color = when (this) {
    VineBloomKind.SWEET_PUMPKIN -> Color(0xFFFACC15)
    VineBloomKind.PUMPKIN -> Color(0xFFFBBF24)
    VineBloomKind.BOTTLE_GOURD -> Color(0xFFFFFDF5)
    VineBloomKind.ASH_GOURD -> Color(0xFFFEF9C3)
    VineBloomKind.PURPLE_VINE -> Color(0xFF9333EA)
    VineBloomKind.RED_VINE -> Color(0xFFE11D48)
    VineBloomKind.YELLOW_VINE -> Color(0xFFFDE047)
    VineBloomKind.WHITE_JASMINE -> Color(0xFFFFFFFF)
}

// 18 densely packed, varied-length cascading vines rooted directly at y=0 (NO floating horizontal bar!)
private val HANGING_VINES = listOf(
    HangingVineSpec(0.030f, 52f, 1f, 5f, 0.2f, 1.15f, 4, listOf(
        BloomNodeSpec(0.42f, -3f, 7.6f, VineBloomKind.WHITE_JASMINE, 12.2f, 0.5f, 92f),
        BloomNodeSpec(0.92f, 2f, 8.8f, VineBloomKind.SWEET_PUMPKIN, 16.0f, 4.1f, 118f)
    )),
    HangingVineSpec(0.082f, 30f, -1f, 4f, 0.9f, 1.38f, 3, listOf(
        BloomNodeSpec(0.50f, 2f, 7.4f, VineBloomKind.RED_VINE, 11.4f, 6.2f, 88f),
        BloomNodeSpec(0.96f, -2f, 7.8f, VineBloomKind.PURPLE_VINE, 12.8f, 2.0f, 100f)
    )),
    HangingVineSpec(0.138f, 68f, 1f, 7f, 1.6f, 1.05f, 5, listOf(
        BloomNodeSpec(0.32f, -3f, 7.8f, VineBloomKind.YELLOW_VINE, 12.6f, 9.0f, 95f),
        BloomNodeSpec(0.64f, 3f, 8.4f, VineBloomKind.WHITE_JASMINE, 13.0f, 3.4f, 110f),
        BloomNodeSpec(0.95f, 0f, 9.2f, VineBloomKind.BOTTLE_GOURD, 16.8f, 8.2f, 115f)
    )),
    HangingVineSpec(0.194f, 38f, -1f, 5f, 2.3f, 1.28f, 3, listOf(
        BloomNodeSpec(0.48f, -2f, 7.6f, VineBloomKind.PURPLE_VINE, 12.0f, 1.8f, 94f),
        BloomNodeSpec(0.94f, 2f, 8.2f, VineBloomKind.RED_VINE, 13.2f, 7.5f, 102f)
    )),
    HangingVineSpec(0.248f, 24f, 1f, 3f, 3.0f, 1.44f, 2, listOf(
        BloomNodeSpec(0.56f, 2f, 7.2f, VineBloomKind.WHITE_JASMINE, 11.2f, 4.9f, 86f),
        BloomNodeSpec(0.98f, -2f, 7.6f, VineBloomKind.YELLOW_VINE, 12.1f, 0.8f, 96f)
    )),
    HangingVineSpec(0.302f, 58f, -1f, 6f, 3.7f, 1.12f, 5, listOf(
        BloomNodeSpec(0.34f, 3f, 7.8f, VineBloomKind.RED_VINE, 12.4f, 5.5f, 96f),
        BloomNodeSpec(0.66f, -3f, 8.0f, VineBloomKind.WHITE_JASMINE, 11.8f, 10.1f, 104f),
        BloomNodeSpec(0.96f, 1f, 9.0f, VineBloomKind.ASH_GOURD, 16.4f, 2.7f, 118f)
    )),
    HangingVineSpec(0.358f, 32f, 1f, 4f, 4.4f, 1.35f, 3, listOf(
        BloomNodeSpec(0.46f, -2f, 7.4f, VineBloomKind.PURPLE_VINE, 11.9f, 8.6f, 90f),
        BloomNodeSpec(0.95f, 2f, 8.0f, VineBloomKind.WHITE_JASMINE, 12.7f, 3.2f, 102f)
    )),
    HangingVineSpec(0.412f, 46f, -1f, 5f, 5.1f, 1.22f, 4, listOf(
        BloomNodeSpec(0.40f, 3f, 7.6f, VineBloomKind.YELLOW_VINE, 12.8f, 6.7f, 92f),
        BloomNodeSpec(0.94f, -1f, 8.6f, VineBloomKind.RED_VINE, 13.4f, 1.2f, 108f)
    )),
    HangingVineSpec(0.468f, 72f, 1f, 7f, 5.8f, 1.02f, 6, listOf(
        BloomNodeSpec(0.28f, -3f, 7.6f, VineBloomKind.WHITE_JASMINE, 11.6f, 4.4f, 88f),
        BloomNodeSpec(0.58f, 3f, 8.2f, VineBloomKind.PURPLE_VINE, 13.1f, 9.8f, 104f),
        BloomNodeSpec(0.96f, 0f, 9.4f, VineBloomKind.PUMPKIN, 16.5f, 5.9f, 114f)
    )),
    HangingVineSpec(0.525f, 28f, -1f, 4f, 0.5f, 1.40f, 3, listOf(
        BloomNodeSpec(0.52f, 2f, 7.4f, VineBloomKind.RED_VINE, 11.5f, 2.5f, 88f),
        BloomNodeSpec(0.96f, -2f, 7.8f, VineBloomKind.WHITE_JASMINE, 12.2f, 7.9f, 98f)
    )),
    HangingVineSpec(0.580f, 50f, 1f, 6f, 1.2f, 1.18f, 4, listOf(
        BloomNodeSpec(0.38f, -3f, 7.6f, VineBloomKind.PURPLE_VINE, 12.6f, 10.4f, 92f),
        BloomNodeSpec(0.94f, 2f, 8.8f, VineBloomKind.BOTTLE_GOURD, 16.2f, 1.6f, 112f)
    )),
    HangingVineSpec(0.636f, 34f, -1f, 4f, 1.9f, 1.32f, 3, listOf(
        BloomNodeSpec(0.48f, -2f, 7.6f, VineBloomKind.YELLOW_VINE, 12.0f, 5.3f, 90f),
        BloomNodeSpec(0.96f, 2f, 8.0f, VineBloomKind.RED_VINE, 13.0f, 9.1f, 100f)
    )),
    HangingVineSpec(0.692f, 64f, 1f, 6f, 2.6f, 1.08f, 5, listOf(
        BloomNodeSpec(0.30f, 3f, 7.8f, VineBloomKind.WHITE_JASMINE, 12.3f, 0.9f, 92f),
        BloomNodeSpec(0.62f, -3f, 8.2f, VineBloomKind.RED_VINE, 13.2f, 6.8f, 104f),
        BloomNodeSpec(0.96f, 0f, 9.2f, VineBloomKind.SWEET_PUMPKIN, 16.6f, 11.4f, 116f)
    )),
    HangingVineSpec(0.748f, 26f, -1f, 3f, 3.3f, 1.46f, 2, listOf(
        BloomNodeSpec(0.55f, 2f, 7.2f, VineBloomKind.PURPLE_VINE, 11.4f, 3.8f, 88f),
        BloomNodeSpec(0.98f, -2f, 7.6f, VineBloomKind.WHITE_JASMINE, 12.5f, 8.4f, 96f)
    )),
    HangingVineSpec(0.804f, 54f, 1f, 6f, 4.0f, 1.14f, 4, listOf(
        BloomNodeSpec(0.40f, -3f, 7.8f, VineBloomKind.YELLOW_VINE, 12.7f, 7.2f, 94f),
        BloomNodeSpec(0.95f, 2f, 9.0f, VineBloomKind.ASH_GOURD, 16.1f, 2.2f, 116f)
    )),
    HangingVineSpec(0.860f, 36f, -1f, 4f, 4.7f, 1.30f, 3, listOf(
        BloomNodeSpec(0.48f, -2f, 7.6f, VineBloomKind.RED_VINE, 12.1f, 4.6f, 92f),
        BloomNodeSpec(0.95f, 2f, 8.0f, VineBloomKind.PURPLE_VINE, 13.0f, 10.6f, 100f)
    )),
    HangingVineSpec(0.916f, 62f, 1f, 6f, 5.4f, 1.07f, 5, listOf(
        BloomNodeSpec(0.32f, 3f, 7.8f, VineBloomKind.WHITE_JASMINE, 12.4f, 1.4f, 92f),
        BloomNodeSpec(0.64f, -3f, 8.0f, VineBloomKind.YELLOW_VINE, 11.9f, 7.6f, 102f),
        BloomNodeSpec(0.96f, 0f, 9.0f, VineBloomKind.PUMPKIN, 16.3f, 3.9f, 112f)
    )),
    HangingVineSpec(0.968f, 34f, -1f, 4f, 0.8f, 1.34f, 3, listOf(
        BloomNodeSpec(0.48f, 2f, 7.4f, VineBloomKind.PURPLE_VINE, 11.8f, 5.8f, 88f),
        BloomNodeSpec(0.96f, -2f, 7.8f, VineBloomKind.RED_VINE, 12.9f, 9.7f, 98f)
    ))
)

// Selected vine stations visited by birds for playful pecking -> sheds real petals on each peck!
private val BIRD_FLOWER_STOPS = listOf(
    Pair(0.138f, 46f),  // vine 2 mid
    Pair(0.302f, 40f),  // vine 5 mid
    Pair(0.468f, 44f),  // vine 8 mid
    Pair(0.692f, 42f),  // vine 12 mid
    Pair(0.804f, 46f),  // vine 14 mid
    Pair(0.916f, 40f)   // vine 16 mid
)

private val BIRD_PECK_PETAL_COLORS = listOf(
    Color(0xFFFFFFFF), // White
    Color(0xFFE11D48), // Red
    Color(0xFF9333EA), // Purple
    Color(0xFFFACC15), // Yellow
    Color(0xFFFB7185), // Rose
    Color(0xFFFBBF24)  // Gold
)

/**
 * Dense living botanical vine curtain hanging directly from the bottom edge of the Top Navigation Bar
 * (zero floating horizontal wire!).
 * - 18 closely packed vines of varied short-to-long lengths swaying smoothly in the wind with tiny slender green leaves.
 * - Real vine lifecycle ONLY (no random disconnected falling flowers):
 *     Bud -> Slowly blooms & grows -> Plump fruit hangs (Sweet Pumpkin / Pumpkin / Bottle Gourd / Ash Gourd) -> Detaches & falls.
 * - Strict alternating wildlife cycle (NEVER together!):
 *     * 0.0s .. 11.2s: Colorful butterfly flutters in & rests ONLY on header text/pills (never on numbers).
 *     * 11.2s .. 27.0s: Little songbirds flutter from flower to flower, peck playfully (releasing matching petals!),
 *       briefly perch on the header edge, and fly away before the next butterfly enters.
 */
@Composable
fun TopBarFloralNatureOverlay(
    enabled: Boolean,
    hourIndex: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(225.dp)
    ) {
        val w = size.width
        val density = if (w > 0f) this.density else 2.75f
        val windGust = sin(elapsedSec * 0.52f) * 0.38f + sin(elapsedSec * 1.18f) * 0.14f

        // 1. Lush, tightly packed hanging vines rooted directly inside the top nav bar edge (y = 0)
        HANGING_VINES.forEachIndexed { vIdx, vine ->
            drawHangingVineWithLeavesAndLifecycleBlooms(
                vine = vine,
                vineIndex = vIdx,
                w = w,
                elapsedSec = elapsedSec,
                windGust = windGust,
                density = density
            )
        }

        // 2. Strict alternating wildlife loop: Butterfly ONLY (0..11.2s) -> Birds ONLY (11.2..27.0s)
        val masterCycleSec = 27.0f
        val masterIdx = (elapsedSec / masterCycleSec).toInt()
        val phaseSec = elapsedSec % masterCycleSec

        if (phaseSec < 11.2f) {
            // ONLY Butterfly active (no birds!)
            drawAlternatingButterfly(
                phaseSec = phaseSec,
                elapsedSec = elapsedSec,
                masterIdx = masterIdx,
                hourIndex = hourIndex,
                w = w,
                density = density
            )
        } else {
            // ONLY Little Birds active (no butterfly!) — hopping vine flower to flower, pecking & shedding petals
            drawAlternatingBirdsWithPeckPetals(
                birdTime = phaseSec - 11.2f,
                elapsedSec = elapsedSec,
                masterIdx = masterIdx,
                hourIndex = hourIndex,
                w = w,
                density = density
            )
        }
    }
}

private fun DrawScope.drawHangingVineWithLeavesAndLifecycleBlooms(
    vine: HangingVineSpec,
    vineIndex: Int,
    w: Float,
    elapsedSec: Float,
    windGust: Float,
    density: Float
) {
    val anchorX = w * vine.xFraction
    val lenPx = vine.lengthDp * density
    val swayPx = (sin(elapsedSec * vine.swayFreq + vine.swayPhase) * 4.5f + windGust * 5.5f) * density

    val p0 = Offset(anchorX, -1.5f * density)
    val p1 = Offset(anchorX + vine.curveDir * vine.curveAmpDp * density + swayPx * 0.35f, lenPx * 0.36f)
    val p2 = Offset(anchorX - vine.curveDir * vine.curveAmpDp * 0.85f * density + swayPx * 0.72f, lenPx * 0.72f)
    val p3 = Offset(anchorX + vine.curveDir * vine.curveAmpDp * 0.4f * density + swayPx, lenPx)

    // Delicate winding green vine stem rooted directly at the top bar
    val vinePath = Path().apply {
        moveTo(p0.x, p0.y)
        cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
    }
    drawPath(
        path = vinePath,
        color = Color(0xFF15803D).copy(alpha = 0.78f),
        style = Stroke(width = 1.45f * density, cap = StrokeCap.Round)
    )

    // Tiny narrow slender green leaves alternating along the vine, swaying with wind
    for (i in 1..vine.leafPairs) {
        val t = (i.toFloat() / (vine.leafPairs + 0.6f)).coerceIn(0.14f, 0.90f)
        val pt = cubicBezier(p0, p1, p2, p3, t)
        val side = if ((i + vineIndex) % 2 == 0) 1f else -1f
        val leafLen = (6.0f + (i % 2) * 1.8f) * density
        val leafW = (2.3f + (i % 2) * 0.7f) * density
        val leafAngle = side * (42f + (i % 3) * 8f) + swayPx * 1.4f
        val leafColor = if (i % 2 == 0) Color(0xFF16A34A) else Color(0xFF22C55E)
        rotate(degrees = leafAngle, pivot = pt) {
            drawSlenderVineLeaf(
                center = Offset(pt.x + side * leafLen * 0.45f, pt.y + 0.8f * density),
                length = leafLen,
                width = leafW,
                color = leafColor.copy(alpha = 0.88f)
            )
        }
    }

    // Real attached flowers & fruits growing right on this vine
    vine.blooms.forEachIndexed { bIdx, bloom ->
        val attachPt = cubicBezier(p0, p1, p2, p3, bloom.tAlongVine)
        val center = Offset(attachPt.x + bloom.sideOffsetDp * density, attachPt.y)
        val maxR = bloom.maxRadiusDp * density
        val t = ((elapsedSec + bloom.cycleOffsetSec) % bloom.cycleDurationSec) / bloom.cycleDurationSec

        if (bloom.kind.hasFruit()) {
            // Bud -> Bloom & grow -> Fruit forms underneath & hangs -> Mature fruit detaches & falls -> Regrow
            when {
                t < 0.14f -> {
                    val u = smoothStep(t / 0.14f)
                    drawVineBud(center, maxR * (0.18f + 0.28f * u), bloom.kind.primaryColor(), 0.72f + 0.28f * u)
                }
                t < 0.54f -> {
                    val bloomU = if (t < 0.38f) smoothStep((t - 0.14f) / 0.24f) else 1f
                    val swell = 0.44f + 0.58f * bloomU + if (t >= 0.38f) 0.05f * sin((t - 0.38f) * 20f) else 0f
                    val rot = (1f - bloomU) * -32f + swayPx * 0.8f
                    rotate(degrees = rot, pivot = center) {
                        drawVineFlower(center, maxR * swell, bloom.kind, 0.96f)
                    }
                }
                t < 0.80f -> {
                    val u = smoothStep((t - 0.54f) / 0.26f)
                    val flowerAlpha = (1f - u * 1.25f).coerceIn(0f, 1f)
                    if (flowerAlpha > 0.05f) {
                        drawVineFlower(center, maxR * (0.98f - 0.45f * u), bloom.kind, flowerAlpha)
                    }
                    val fruitOffset = Offset(center.x + swayPx * 0.16f * u, center.y + (5.5f + 5.5f * u) * density)
                    drawMiniGourdFruit(
                        center = fruitOffset,
                        sizePx = maxR * (0.34f + 0.82f * u),
                        kind = bloom.kind,
                        alpha = 0.94f
                    )
                }
                t < 0.95f -> {
                    val u = (t - 0.80f) / 0.15f
                    val fallY = center.y + 11f * density + smoothStep(u) * bloom.fallDistanceDp * density
                    val driftX = center.x + sin(u * PI.toFloat() * 2f + vine.swayPhase + bIdx) * 8f * density
                    val alpha = (1f - smoothStep((u - 0.32f).coerceAtLeast(0f) / 0.68f)).coerceIn(0f, 1f)
                    rotate(degrees = u * 38f * if (bIdx % 2 == 0) 1f else -1f, pivot = Offset(driftX, fallY)) {
                        drawMiniGourdFruit(Offset(driftX, fallY), maxR * 1.16f, bloom.kind, alpha * 0.90f)
                    }
                }
            }
        } else {
            // Vine flowers (White, Red, Purple, Yellow): Bud -> Bloom & grow -> Sway -> Detach & gently fall
            when {
                t < 0.16f -> {
                    val u = smoothStep(t / 0.16f)
                    drawVineBud(center, maxR * (0.20f + 0.28f * u), bloom.kind.primaryColor(), 0.72f + 0.28f * u)
                }
                t < 0.74f -> {
                    val bloomU = if (t < 0.44f) smoothStep((t - 0.16f) / 0.28f) else 1f
                    val growth = 0.46f + 0.56f * bloomU + if (t >= 0.44f) 0.05f * sin((t - 0.44f) * 18f) else 0f
                    val rot = (1f - bloomU) * -40f + swayPx * 0.9f
                    rotate(degrees = rot, pivot = center) {
                        drawVineFlower(center, maxR * growth, bloom.kind, 0.96f)
                    }
                }
                t < 0.95f -> {
                    val u = (t - 0.74f) / 0.21f
                    val fallY = center.y + smoothStep(u) * bloom.fallDistanceDp * density
                    val driftX = center.x + sin(u * PI.toFloat() * 2.4f + vine.swayPhase + bIdx) * 11f * density
                    val alpha = (1f - smoothStep((u - 0.30f).coerceAtLeast(0f) / 0.70f)).coerceIn(0f, 1f)
                    rotate(degrees = u * 110f * if (vineIndex % 2 == 0) 1f else -1f, pivot = Offset(driftX, fallY)) {
                        drawVineFlower(Offset(driftX, fallY), maxR * (1.02f - 0.16f * u), bloom.kind, alpha * 0.92f)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAlternatingButterfly(
    phaseSec: Float,
    elapsedSec: Float,
    masterIdx: Int,
    hourIndex: Int,
    w: Float,
    density: Float
) {
    if (phaseSec > 10.6f) return
    val palette = BUTTERFLY_PALETTES[(masterIdx + hourIndex) % BUTTERFLY_PALETTES.size]
    val perch = when (masterIdx % 4) {
        0 -> Offset(w * 0.26f, 38f * density)  // Date bar left text
        1 -> Offset(w * 0.74f, 38f * density)  // Date bar right text
        2 -> Offset(w * 0.34f, 96f * density)  // Hero title "হিসাব বিবরণী"
        else -> Offset(w * 0.84f, 96f * density) // Hero "দৈনিক" pill
    }

    val enterFromRight = (masterIdx % 2 == 0)
    val startPos = Offset(if (enterFromRight) w + 26f * density else -26f * density, 26f * density)
    val endPos = Offset(if (enterFromRight) -28f * density else w + 28f * density, 28f * density)

    val pos: Offset
    val headingDeg: Float
    val wingScaleX: Float
    val alpha: Float

    when {
        phaseSec < 2.6f -> {
            val u = smoothStep(phaseSec / 2.6f)
            val ctrl = Offset(lerpFloat(startPos.x, perch.x, 0.45f), (18f + sin(u * PI.toFloat()) * 26f) * density)
            pos = quadBezier(startPos, ctrl, perch, u)
            val nextPos = quadBezier(startPos, ctrl, perch, (u + 0.03f).coerceAtMost(1f))
            headingDeg = atan2((nextPos.y - pos.y).toDouble(), (nextPos.x - pos.x).toDouble()).toFloat() * (180f / PI.toFloat()) + 90f
            wingScaleX = 0.28f + 0.72f * abs(sin(elapsedSec * 15.5f))
            alpha = (phaseSec / 0.45f).coerceIn(0f, 1f)
        }
        phaseSec < 7.4f -> {
            val rest = phaseSec - 2.6f
            pos = Offset(perch.x + sin(rest * 1.4f) * 1.4f * density, perch.y + cos(rest * 1.9f) * 1.0f * density)
            headingDeg = if (enterFromRight) -18f else 18f
            wingScaleX = 0.34f + 0.66f * (0.5f + 0.5f * sin(rest * 2.5f))
            alpha = 1f
        }
        else -> {
            val u = smoothStep((phaseSec - 7.4f) / 3.2f)
            val ctrl = Offset(lerpFloat(perch.x, endPos.x, 0.50f), (perch.y - 34f * density).coerceAtLeast(10f * density))
            pos = quadBezier(perch, ctrl, endPos, u)
            val nextPos = quadBezier(perch, ctrl, endPos, (u + 0.03f).coerceAtMost(1f))
            headingDeg = atan2((nextPos.y - pos.y).toDouble(), (nextPos.x - pos.x).toDouble()).toFloat() * (180f / PI.toFloat()) + 90f
            wingScaleX = 0.26f + 0.74f * abs(sin(elapsedSec * 17.5f))
            alpha = ((10.6f - phaseSec) / 0.55f).coerceIn(0f, 1f)
        }
    }

    drawButterfly(pos, 30f * density, headingDeg, wingScaleX, palette, alpha)
}

private fun DrawScope.drawAlternatingBirdsWithPeckPetals(
    birdTime: Float,
    elapsedSec: Float,
    masterIdx: Int,
    hourIndex: Int,
    w: Float,
    density: Float
) {
    // Two cute songbirds enter slightly staggered, hop across hanging vine flowers, peck & release real petals!
    val duration = 15.8f
    for (birdIdx in 0..1) {
        val localOffset = birdIdx * 2.1f
        val bt = birdTime - localOffset
        if (bt < 0f || bt > duration - localOffset - 0.3f) continue

        val palette = BIRD_PALETTES[(masterIdx + birdIdx + hourIndex) % BIRD_PALETTES.size]
        val fromLeft = (birdIdx == 0) xor (masterIdx % 2 == 1)

        val stopAIdx = (masterIdx * 2 + birdIdx * 3) % BIRD_FLOWER_STOPS.size
        val stopBIdx = (stopAIdx + 2) % BIRD_FLOWER_STOPS.size
        val stopCIdx = (stopAIdx + 4) % BIRD_FLOWER_STOPS.size

        val stopA = Offset(w * BIRD_FLOWER_STOPS[stopAIdx].first, BIRD_FLOWER_STOPS[stopAIdx].second * density)
        val stopB = Offset(w * BIRD_FLOWER_STOPS[stopBIdx].first, BIRD_FLOWER_STOPS[stopBIdx].second * density)
        val heroPerch = Offset(w * if (birdIdx == 0) 0.33f else 0.78f, 94f * density)

        val entry = Offset(if (fromLeft) -28f * density else w + 28f * density, (22f + birdIdx * 18f) * density)
        val exit = Offset(if (fromLeft) w + 28f * density else -28f * density, (20f + birdIdx * 16f) * density)

        val maxEnd = duration - localOffset - 0.3f
        val pos: Offset
        var facingRight = fromLeft
        var wingFlap = 0f
        var peckTiltDeg = 0f
        var alpha = 1f

        when {
            bt < 1.9f -> {
                val u = smoothStep(bt / 1.9f)
                val ctrl = Offset(lerpFloat(entry.x, stopA.x, 0.5f), (16f * density))
                pos = quadBezier(entry, ctrl, stopA, u)
                facingRight = stopA.x >= entry.x
                wingFlap = sin(elapsedSec * 21f + birdIdx)
                alpha = (bt / 0.35f).coerceIn(0f, 1f)
            }
            bt < 4.2f -> {
                // Perched on flower A — playful pecking!
                val p = (bt - 1.9f) / 2.3f
                pos = Offset(stopA.x, stopA.y - 6f * density)
                facingRight = stopB.x >= stopA.x
                peckTiltDeg = abs(sin(p * PI.toFloat() * 4f)) * 28f
            }
            bt < 5.8f -> {
                val u = smoothStep((bt - 4.2f) / 1.6f)
                val ctrl = Offset(lerpFloat(stopA.x, stopB.x, 0.5f), minOf(stopA.y, stopB.y) - 22f * density)
                pos = quadBezier(stopA, ctrl, stopB, u)
                facingRight = stopB.x >= stopA.x
                wingFlap = sin(elapsedSec * 22f + birdIdx)
            }
            bt < 8.1f -> {
                // Perched on flower B — playful pecking!
                val p = (bt - 5.8f) / 2.3f
                pos = Offset(stopB.x, stopB.y - 6f * density)
                facingRight = heroPerch.x >= stopB.x
                peckTiltDeg = abs(sin(p * PI.toFloat() * 4f)) * 30f
            }
            bt < 9.7f -> {
                val u = smoothStep((bt - 8.1f) / 1.6f)
                val ctrl = Offset(lerpFloat(stopB.x, heroPerch.x, 0.5f), 58f * density)
                pos = quadBezier(stopB, ctrl, heroPerch, u)
                facingRight = heroPerch.x >= stopB.x
                wingFlap = sin(elapsedSec * 20f + birdIdx)
            }
            bt < 11.4f -> {
                // Brief calm rest on Hero header edge (NOT numbers)
                val p = (bt - 9.7f) / 1.7f
                pos = Offset(heroPerch.x, heroPerch.y - 4f * density + sin(p * PI.toFloat() * 3f) * 1.2f * density)
                facingRight = exit.x >= heroPerch.x
                peckTiltDeg = abs(sin(p * PI.toFloat() * 2f)) * 12f
            }
            else -> {
                val u = smoothStep(((bt - 11.4f) / (maxEnd - 11.4f).coerceAtLeast(1f)).coerceIn(0f, 1f))
                val ctrl = Offset(lerpFloat(heroPerch.x, exit.x, 0.5f), 32f * density)
                pos = quadBezier(heroPerch, ctrl, exit, u)
                facingRight = exit.x >= heroPerch.x
                wingFlap = sin(elapsedSec * 23f + birdIdx)
                alpha = ((maxEnd - bt) / 0.5f).coerceIn(0f, 1f)
            }
        }

        // Draw falling petal bursts released strictly when the bird pecks flower A & flower B!
        drawPeckPetalBurst(
            origin = stopA,
            elapsedSinceStart = bt - 2.1f,
            color = BIRD_PECK_PETAL_COLORS[stopAIdx % BIRD_PECK_PETAL_COLORS.size],
            seed = birdIdx * 7 + stopAIdx,
            density = density
        )
        drawPeckPetalBurst(
            origin = stopB,
            elapsedSinceStart = bt - 6.0f,
            color = BIRD_PECK_PETAL_COLORS[stopCIdx % BIRD_PECK_PETAL_COLORS.size],
            seed = birdIdx * 11 + stopBIdx,
            density = density
        )

        drawCuteBird(
            center = pos,
            sizePx = 22f * density,
            facingRight = facingRight,
            wingFlap = wingFlap,
            peckTiltDeg = peckTiltDeg,
            palette = palette,
            alpha = alpha
        )
    }
}

private fun DrawScope.drawPeckPetalBurst(
    origin: Offset,
    elapsedSinceStart: Float,
    color: Color,
    seed: Int,
    density: Float
) {
    if (elapsedSinceStart < 0f || elapsedSinceStart > 3.6f) return
    val count = 5
    for (i in 0 until count) {
        val delay = i * 0.22f
        val pt = elapsedSinceStart - delay
        if (pt < 0f || pt > 2.6f) continue
        val u = pt / 2.6f
        val spreadDir = (i - (count - 1) * 0.5f) * 14f * density
        val px = origin.x + spreadDir * (0.3f + 0.7f * u) + sin(u * PI.toFloat() * 3f + seed + i) * 6f * density
        val py = origin.y + 4f * density + smoothStep(u) * (76f + (i % 3) * 18f) * density
        val alpha = (1f - smoothStep((u - 0.35f).coerceAtLeast(0f) / 0.65f)).coerceIn(0f, 1f) * 0.92f
        val rot = (u * 190f + i * 50f) * if ((i + seed) % 2 == 0) 1f else -1f
        rotate(degrees = rot, pivot = Offset(px, py)) {
            drawCurvedPetal(Offset(px, py), radius = (3.6f + (i % 2) * 1.1f) * density, color = color.copy(alpha = alpha))
        }
    }
}

private fun DrawScope.drawCuteBird(
    center: Offset,
    sizePx: Float,
    facingRight: Boolean,
    wingFlap: Float,
    peckTiltDeg: Float,
    palette: BirdPalette,
    alpha: Float
) {
    val dir = if (facingRight) 1f else -1f
    rotate(degrees = dir * peckTiltDeg, pivot = center) {
        // Tail feathers
        val tail = Path().apply {
            moveTo(center.x - dir * sizePx * 0.26f, center.y)
            lineTo(center.x - dir * sizePx * 0.76f, center.y - sizePx * 0.22f)
            lineTo(center.x - dir * sizePx * 0.66f, center.y + sizePx * 0.14f)
            close()
        }
        drawPath(path = tail, color = palette.wing.copy(alpha = alpha * 0.92f))

        // Plump little body
        drawOval(
            color = palette.back.copy(alpha = alpha),
            topLeft = Offset(center.x - sizePx * 0.38f, center.y - sizePx * 0.24f),
            size = Size(sizePx * 0.76f, sizePx * 0.48f)
        )
        // Bright sunny belly
        drawOval(
            color = palette.belly.copy(alpha = alpha * 0.95f),
            topLeft = Offset(center.x - sizePx * 0.24f, center.y - sizePx * 0.02f),
            size = Size(sizePx * 0.50f, sizePx * 0.26f)
        )

        // Flapping wing
        val wingLift = wingFlap * sizePx * 0.32f
        val wing = Path().apply {
            moveTo(center.x - dir * sizePx * 0.08f, center.y - sizePx * 0.04f)
            quadraticTo(
                center.x - dir * sizePx * 0.30f,
                center.y - sizePx * 0.36f - wingLift,
                center.x - dir * sizePx * 0.44f,
                center.y - sizePx * 0.02f - wingLift * 0.75f
            )
            quadraticTo(
                center.x - dir * sizePx * 0.18f,
                center.y + sizePx * 0.12f,
                center.x - dir * sizePx * 0.08f,
                center.y - sizePx * 0.04f
            )
            close()
        }
        drawPath(path = wing, color = palette.wing.copy(alpha = alpha))

        // Head
        val headCenter = Offset(center.x + dir * sizePx * 0.30f, center.y - sizePx * 0.18f)
        drawCircle(color = palette.back.copy(alpha = alpha), radius = sizePx * 0.20f, center = headCenter)
        drawCircle(
            color = palette.cheek.copy(alpha = alpha * 0.78f),
            radius = sizePx * 0.055f,
            center = Offset(headCenter.x + dir * sizePx * 0.04f, headCenter.y + sizePx * 0.06f)
        )
        // Tiny sparkling eye
        drawCircle(
            color = Color(0xFF0F172A).copy(alpha = alpha),
            radius = sizePx * 0.042f,
            center = Offset(headCenter.x + dir * sizePx * 0.07f, headCenter.y - sizePx * 0.04f)
        )
        // Tiny beak
        val beak = Path().apply {
            moveTo(headCenter.x + dir * sizePx * 0.16f, headCenter.y - sizePx * 0.04f)
            lineTo(headCenter.x + dir * sizePx * 0.34f, headCenter.y + sizePx * 0.02f)
            lineTo(headCenter.x + dir * sizePx * 0.16f, headCenter.y + sizePx * 0.07f)
            close()
        }
        drawPath(path = beak, color = palette.beak.copy(alpha = alpha))
    }
}

private fun DrawScope.drawSlenderVineLeaf(
    center: Offset,
    length: Float,
    width: Float,
    color: Color
) {
    val halfL = length * 0.5f
    val halfW = width * 0.5f
    val path = Path().apply {
        moveTo(center.x, center.y - halfL)
        quadraticTo(center.x + halfW, center.y, center.x, center.y + halfL)
        quadraticTo(center.x - halfW, center.y, center.x, center.y - halfL)
        close()
    }
    drawPath(path = path, color = color)
    drawLine(
        color = Color(0xFF064E3B).copy(alpha = 0.34f),
        start = Offset(center.x, center.y - halfL * 0.72f),
        end = Offset(center.x, center.y + halfL * 0.72f),
        strokeWidth = (length * 0.07f).coerceAtLeast(0.5f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawVineBud(center: Offset, radius: Float, tipColor: Color, alpha: Float) {
    drawOval(
        color = Color(0xFF16A34A).copy(alpha = alpha * 0.85f),
        topLeft = Offset(center.x - radius * 0.62f, center.y - radius * 0.78f),
        size = Size(radius * 1.24f, radius * 1.15f)
    )
    drawOval(
        color = tipColor.copy(alpha = alpha),
        topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.25f),
        size = Size(radius * 0.96f, radius * 1.25f)
    )
}

private fun DrawScope.drawVineFlower(
    center: Offset,
    radius: Float,
    kind: VineBloomKind,
    alpha: Float
) {
    when (kind) {
        VineBloomKind.SWEET_PUMPKIN -> drawBlossomShape(center, radius, 5, Color(0xFFFACC15).copy(alpha = alpha), Color(0xFFEA580C).copy(alpha = alpha), Color(0xFFB45309).copy(alpha = alpha * 0.34f), pointed = true)
        VineBloomKind.PUMPKIN -> drawBlossomShape(center, radius, 5, Color(0xFFFBBF24).copy(alpha = alpha), Color(0xFFD97706).copy(alpha = alpha), Color(0xFF92400E).copy(alpha = alpha * 0.34f), pointed = true)
        VineBloomKind.BOTTLE_GOURD -> drawBlossomShape(center, radius, 5, Color(0xFFFFFDF5).copy(alpha = alpha), Color(0xFFA3E635).copy(alpha = alpha), Color(0xFF64748B).copy(alpha = alpha * 0.30f), pointed = false)
        VineBloomKind.ASH_GOURD -> drawBlossomShape(center, radius, 5, Color(0xFFFEF9C3).copy(alpha = alpha), Color(0xFF84CC16).copy(alpha = alpha), Color(0xFF65A30D).copy(alpha = alpha * 0.28f), pointed = false)
        VineBloomKind.PURPLE_VINE -> drawBlossomShape(center, radius, 5, Color(0xFF9333EA).copy(alpha = alpha), Color(0xFFFAF5FF).copy(alpha = alpha), Color(0xFF581C87).copy(alpha = alpha * 0.30f), pointed = false)
        VineBloomKind.RED_VINE -> drawBlossomShape(center, radius, 5, Color(0xFFE11D48).copy(alpha = alpha), Color(0xFFFDE047).copy(alpha = alpha), Color(0xFF881337).copy(alpha = alpha * 0.28f), pointed = false)
        VineBloomKind.YELLOW_VINE -> drawBlossomShape(center, radius, 6, Color(0xFFFDE047).copy(alpha = alpha), Color(0xFFEA580C).copy(alpha = alpha), Color(0xFFA16207).copy(alpha = alpha * 0.28f), pointed = false)
        VineBloomKind.WHITE_JASMINE -> drawBlossomShape(center, radius, 6, Color(0xFFFFFFFF).copy(alpha = alpha), Color(0xFFFBBF24).copy(alpha = alpha), Color(0xFF475569).copy(alpha = alpha * 0.26f), pointed = false)
    }
}

private fun DrawScope.drawMiniGourdFruit(
    center: Offset,
    sizePx: Float,
    kind: VineBloomKind,
    alpha: Float
) {
    when (kind) {
        VineBloomKind.SWEET_PUMPKIN, VineBloomKind.PUMPKIN -> {
            val rx = sizePx * 0.65f
            val ry = sizePx * 0.48f
            val c1 = if (kind == VineBloomKind.SWEET_PUMPKIN) Color(0xFFFB923C) else Color(0xFFF59E0B)
            val c2 = if (kind == VineBloomKind.SWEET_PUMPKIN) Color(0xFFEA580C) else Color(0xFFD97706)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha)),
                    center = Offset(center.x - rx * 0.2f, center.y - ry * 0.2f),
                    radius = rx * 1.3f
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = Color(0xFF9A3412).copy(alpha = alpha * 0.42f),
                topLeft = Offset(center.x - rx * 0.45f, center.y - ry),
                size = Size(rx * 0.90f, ry * 2f),
                style = Stroke(width = (sizePx * 0.06f).coerceAtLeast(0.7f))
            )
            drawLine(
                color = Color(0xFF15803D).copy(alpha = alpha),
                start = Offset(center.x, center.y - ry - sizePx * 0.14f),
                end = Offset(center.x, center.y - ry + sizePx * 0.04f),
                strokeWidth = (sizePx * 0.11f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }
        VineBloomKind.ASH_GOURD -> {
            // Oblong frosted pale lime-white ash gourd (চাল কুমড়া)
            val rx = sizePx * 0.44f
            val ry = sizePx * 0.60f
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFECFCCB).copy(alpha = alpha), Color(0xFFBBF7D0).copy(alpha = alpha)),
                    start = Offset(center.x, center.y - ry),
                    end = Offset(center.x, center.y + ry)
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = Color(0xFF4D7C0F).copy(alpha = alpha * 0.28f),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 0.8f)
            )
        }
        else -> {
            // Teardrop pale-green bottle gourd (লাউ)
            val path = Path().apply {
                moveTo(center.x, center.y - sizePx * 0.60f)
                cubicTo(center.x + sizePx * 0.25f, center.y - sizePx * 0.40f, center.x + sizePx * 0.50f, center.y + sizePx * 0.10f, center.x + sizePx * 0.40f, center.y + sizePx * 0.46f)
                cubicTo(center.x + sizePx * 0.26f, center.y + sizePx * 0.70f, center.x - sizePx * 0.26f, center.y + sizePx * 0.70f, center.x - sizePx * 0.40f, center.y + sizePx * 0.46f)
                cubicTo(center.x - sizePx * 0.50f, center.y + sizePx * 0.10f, center.x - sizePx * 0.25f, center.y - sizePx * 0.40f, center.x, center.y - sizePx * 0.60f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF86EFAC).copy(alpha = alpha), Color(0xFF4ADE80).copy(alpha = alpha), Color(0xFF16A34A).copy(alpha = alpha * 0.9f)),
                    start = Offset(center.x, center.y - sizePx * 0.6f),
                    end = Offset(center.x, center.y + sizePx * 0.65f)
                )
            )
            drawPath(path = path, color = Color(0xFF14532D).copy(alpha = alpha * 0.28f), style = Stroke(width = 0.8f))
        }
    }
}

private fun DrawScope.drawBlossomShape(
    center: Offset,
    radius: Float,
    petalCount: Int,
    petalColor: Color,
    centerColor: Color,
    outlineColor: Color,
    pointed: Boolean
) {
    if (pointed) {
        val path = Path()
        val pts = petalCount * 2
        for (i in 0 until pts) {
            val angle = (i * (360f / pts) - 90f) * (PI.toFloat() / 180f)
            val r = if (i % 2 == 0) radius * 1.08f else radius * 0.48f
            val px = center.x + cos(angle) * r
            val py = center.y + sin(angle) * r
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path = path, color = petalColor)
        drawPath(path = path, color = outlineColor, style = Stroke(width = (radius * 0.07f).coerceAtLeast(0.5f)))
    } else {
        val dist = radius * 0.54f
        val pr = radius * 0.48f
        for (i in 0 until petalCount) {
            val angle = (i * (360f / petalCount)) * (PI.toFloat() / 180f)
            val px = center.x + cos(angle) * dist
            val py = center.y + sin(angle) * dist
            drawCircle(color = petalColor, radius = pr, center = Offset(px, py))
            drawCircle(color = outlineColor, radius = pr, center = Offset(px, py), style = Stroke(width = (radius * 0.07f).coerceAtLeast(0.5f)))
        }
    }
    drawCircle(color = centerColor, radius = radius * 0.26f, center = center)
}

private fun DrawScope.drawCurvedPetal(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius * 1.1f)
        cubicTo(center.x + radius * 1.0f, center.y - radius * 0.4f, center.x + radius * 0.72f, center.y + radius * 0.92f, center.x, center.y + radius * 1.05f)
        cubicTo(center.x - radius * 0.72f, center.y + radius * 0.85f, center.x - radius * 0.9f, center.y - radius * 0.35f, center.x, center.y - radius * 1.1f)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawButterfly(
    center: Offset,
    sizePx: Float,
    headingDeg: Float,
    wingScaleX: Float,
    palette: ButterflyPalette,
    alpha: Float
) {
    val sx = wingScaleX.coerceIn(0.18f, 1f)
    val foreH = sizePx * 0.62f
    val foreW = sizePx * 0.64f * sx
    val hindH = sizePx * 0.44f
    val hindW = sizePx * 0.46f * sx

    rotate(degrees = headingDeg, pivot = center) {
        drawOval(
            color = Color.Black.copy(alpha = alpha * 0.14f),
            topLeft = Offset(center.x - sizePx * 0.36f * sx, center.y - sizePx * 0.14f),
            size = Size(sizePx * 0.72f * sx, sizePx * 0.56f)
        )
        for (side in listOf(-1f, 1f)) {
            val fore = Path().apply {
                moveTo(center.x, center.y - sizePx * 0.06f)
                cubicTo(center.x + side * foreW * 0.62f, center.y - foreH * 1.05f, center.x + side * foreW * 1.24f, center.y - foreH * 0.48f, center.x + side * foreW * 0.94f, center.y + sizePx * 0.14f)
                cubicTo(center.x + side * foreW * 0.56f, center.y + sizePx * 0.24f, center.x + side * foreW * 0.16f, center.y + sizePx * 0.14f, center.x, center.y - sizePx * 0.06f)
                close()
            }
            drawPath(
                path = fore,
                brush = Brush.linearGradient(
                    colors = listOf(palette.primary.copy(alpha = alpha * 0.95f), palette.secondary.copy(alpha = alpha * 0.90f)),
                    start = Offset(center.x, center.y - foreH * 0.8f),
                    end = Offset(center.x + side * foreW, center.y + sizePx * 0.15f)
                )
            )
            drawPath(path = fore, color = palette.outline.copy(alpha = alpha * 0.50f), style = Stroke(width = 1.0f))
            drawCircle(color = palette.spot.copy(alpha = alpha * 0.88f), radius = sizePx * 0.075f * sx.coerceAtLeast(0.42f), center = Offset(center.x + side * foreW * 0.64f, center.y - foreH * 0.26f))

            val hind = Path().apply {
                moveTo(center.x, center.y + sizePx * 0.04f)
                cubicTo(center.x + side * hindW * 0.88f, center.y + sizePx * 0.08f, center.x + side * hindW * 0.96f, center.y + hindH * 0.95f, center.x + side * hindW * 0.44f, center.y + hindH * 1.12f)
                cubicTo(center.x + side * hindW * 0.14f, center.y + hindH * 0.96f, center.x, center.y + hindH * 0.52f, center.x, center.y + sizePx * 0.04f)
                close()
            }
            drawPath(path = hind, color = palette.secondary.copy(alpha = alpha * 0.88f))
            drawPath(path = hind, color = palette.outline.copy(alpha = alpha * 0.45f), style = Stroke(width = 0.85f))
        }
        drawLine(color = palette.outline.copy(alpha = alpha), start = Offset(center.x, center.y - sizePx * 0.25f), end = Offset(center.x, center.y + sizePx * 0.30f), strokeWidth = (sizePx * 0.088f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        drawCircle(color = palette.outline.copy(alpha = alpha), radius = (sizePx * 0.068f).coerceAtLeast(1.6f), center = Offset(center.x, center.y - sizePx * 0.26f))
        drawLine(color = palette.outline.copy(alpha = alpha * 0.82f), start = Offset(center.x - sizePx * 0.02f, center.y - sizePx * 0.28f), end = Offset(center.x - sizePx * 0.17f, center.y - sizePx * 0.48f), strokeWidth = 1.0f, cap = StrokeCap.Round)
        drawLine(color = palette.outline.copy(alpha = alpha * 0.82f), start = Offset(center.x + sizePx * 0.02f, center.y - sizePx * 0.28f), end = Offset(center.x + sizePx * 0.17f, center.y - sizePx * 0.48f), strokeWidth = 1.0f, cap = StrokeCap.Round)
    }
}

private fun smoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val omt = 1f - t
    return Offset(
        x = omt * omt * p0.x + 2f * omt * t * p1.x + t * t * p2.x,
        y = omt * omt * p0.y + 2f * omt * t * p1.y + t * t * p2.y
    )
}

private fun cubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val omt = 1f - t
    val omt2 = omt * omt
    val t2 = t * t
    return Offset(
        x = omt2 * omt * p0.x + 3f * omt2 * t * p1.x + 3f * omt * t2 * p2.x + t2 * t * p3.x,
        y = omt2 * omt * p0.y + 3f * omt2 * t * p1.y + 3f * omt * t2 * p2.y + t2 * t * p3.y
    )
}
