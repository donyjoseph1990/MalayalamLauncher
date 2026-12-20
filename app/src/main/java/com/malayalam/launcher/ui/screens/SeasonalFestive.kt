package com.malayalam.launcher.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class FestivePhase(val label: String, val scheduleHint: String) {
    NONE("Auto (Live Date)", "Normal live schedule"),
    ADVANCED_CHRISTMAS("Advanced Happy Christmas", "Dec 21 – Dec 24 (6 PM)"),
    MERRY_CHRISTMAS("Merry Christmas", "Dec 24 (6 PM) – Dec 28"),
    WELCOME_2027("Welcome 2027 + Countdown", "Dec 29 – Dec 31 (11:54 PM)"),
    FINAL_COUNTDOWN("2027 Final 5-Min Countdown", "Dec 31 (11:55 PM – 11:59 PM)"),
    NEW_YEAR_FIREWORKS("Happy New Year 2027", "Jan 1 (12:00 AM) – Jan 2 (11:59 PM)")
}

object FestivePreviewState {
    var previewOverride by mutableStateOf<FestivePhase?>(null)
}

fun resolveFestivePhase(now: ZonedDateTime): FestivePhase {
    val m = now.monthValue
    val d = now.dayOfMonth
    val h = now.hour
    val min = now.minute
    return when {
        m == 1 && d in 1..2 ->
            FestivePhase.NEW_YEAR_FIREWORKS
        m == 12 && d == 31 && h == 23 && min >= 55 ->
            FestivePhase.FINAL_COUNTDOWN
        m == 12 && d >= 29 ->
            FestivePhase.WELCOME_2027
        (m == 12 && d == 24 && h >= 18) || (m == 12 && d in 25..28) ->
            FestivePhase.MERRY_CHRISTMAS
        (m == 12 && d in 21..23) || (m == 12 && d == 24 && h < 18) ->
            FestivePhase.ADVANCED_CHRISTMAS
        else -> FestivePhase.NONE
    }
}

private fun computeCountdownText(
    phase: FestivePhase,
    now: ZonedDateTime,
    isPreview: Boolean
): String? {
    return when (phase) {
        FestivePhase.FINAL_COUNTDOWN -> {
            val remSec = if (isPreview && !(now.monthValue == 12 && now.dayOfMonth == 31 && now.hour == 23 && now.minute >= 55)) {
                (299L - (now.second % 60L)).coerceIn(0L, 299L)
            } else {
                val nextDayStart = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                Duration.between(now, nextDayStart).seconds.coerceIn(0L, 3599L)
            }
            val mm = remSec / 60L
            val ss = remSec % 60L
            String.format(Locale.US, "%02d:%02d", mm, ss)
        }
        FestivePhase.WELCOME_2027 -> {
            if (isPreview && !(now.monthValue == 12 && now.dayOfMonth >= 29)) {
                val mm = (44 - (now.second / 30)).coerceAtLeast(0)
                String.format(Locale.US, "2d 15h %02dm", mm)
            } else {
                val targetYear = if (now.monthValue == 12) now.year + 1 else now.year
                val newYearStart = ZonedDateTime.of(targetYear, 1, 1, 0, 0, 0, 0, now.zone)
                val totalSec = Duration.between(now, newYearStart).seconds.coerceAtLeast(0L)
                val days = totalSec / 86_400L
                val hours = (totalSec % 86_400L) / 3_600L
                val mins = (totalSec % 3_600L) / 60L
                if (days > 0L) {
                    "${days}d ${hours}h ${mins}m"
                } else {
                    String.format(Locale.US, "%02dh %02dm", hours, mins)
                }
            }
        }
        else -> null
    }
}

@Composable
fun NewYearSystemBarsEffect(isDarkSky: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isDarkSky) {
        if (!isDarkSky || view.isInEditMode) {
            return@DisposableEffect onDispose {}
        }
        val activity = generateSequence(view.context) { ctx ->
            if (ctx is ContextWrapper) ctx.baseContext else null
        }.filterIsInstance<Activity>().firstOrNull()
        val window = activity?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val prevLightStatus = controller.isAppearanceLightStatusBars
        val prevLightNav = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose {
            controller.isAppearanceLightStatusBars = prevLightStatus
            controller.isAppearanceLightNavigationBars = prevLightNav
        }
    }
}

private data class PillColors(
    val bgStart: Color,
    val bgEnd: Color,
    val borderBase: Color,
    val borderHi: Color,
    val glowColor: Color,
    val textColor: Color
)

@Composable
fun FestiveWishPill(
    phase: FestivePhase,
    now: ZonedDateTime,
    targetYear: Int,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false
) {
    if (phase == FestivePhase.NONE) return

    val transition = rememberInfiniteTransition(label = "festivePillV2")
    val shimmerPos by transition.animateFloat(
        initialValue = -0.40f,
        targetValue = 1.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    FestivePhase.FINAL_COUNTDOWN -> 2200
                    FestivePhase.MERRY_CHRISTMAS -> 3300
                    FestivePhase.ADVANCED_CHRISTMAS -> 3600
                    else -> 4000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pillShimmer"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == FestivePhase.FINAL_COUNTDOWN) 950 else 1750,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pillPulse"
    )
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pillDrift"
    )

    val mainText = when (phase) {
        FestivePhase.ADVANCED_CHRISTMAS -> "Advanced Happy Christmas"
        FestivePhase.MERRY_CHRISTMAS -> "Merry Christmas"
        FestivePhase.WELCOME_2027 -> "Welcome $targetYear"
        FestivePhase.FINAL_COUNTDOWN -> "$targetYear in"
        FestivePhase.NEW_YEAR_FIREWORKS -> "Happy New Year $targetYear"
        FestivePhase.NONE -> ""
    }
    val countdownText = computeCountdownText(phase, now, isPreview)

    val colors = when (phase) {
        FestivePhase.ADVANCED_CHRISTMAS -> PillColors(
            bgStart = Color(0xF00E3F5B), // Royal Sapphire-Teal (no crimson red)
            bgEnd = Color(0xF01B5A7A),
            borderBase = Color(0xB8E5C168),
            borderHi = Color(0xFFFFF5CE),
            glowColor = Color(0xFF4CA8CC),
            textColor = Color(0xFFFFF9EC)
        )
        FestivePhase.MERRY_CHRISTMAS -> PillColors(
            bgStart = Color(0xF20B442A), // Rich Emerald-Pine
            bgEnd = Color(0xF21D6E45),
            borderBase = Color(0xCCF0C967),
            borderHi = Color(0xFFFFF6CE),
            glowColor = Color(0xFFEAC15B),
            textColor = Color(0xFFFFF8E5)
        )
        FestivePhase.WELCOME_2027 -> PillColors(
            bgStart = Color(0xF00E1D3A),
            bgEnd = Color(0xF01C3560),
            borderBase = Color(0xBCE8C46A),
            borderHi = Color(0xFFFFF4CA),
            glowColor = Color(0xFFDFB85A),
            textColor = Color(0xFFFFF6E0)
        )
        FestivePhase.FINAL_COUNTDOWN -> PillColors(
            bgStart = Color(0xF50C1830),
            bgEnd = Color(0xF51E325A),
            borderBase = Color(0xE0F5CF70),
            borderHi = Color(0xFFFFFFFF),
            glowColor = Color(0xFFFFD86B),
            textColor = Color(0xFFFFFBF0)
        )
        FestivePhase.NEW_YEAR_FIREWORKS -> PillColors(
            bgStart = Color(0xDE0B162C),
            bgEnd = Color(0xDE1A2D54),
            borderBase = Color(0xCCF0CB72),
            borderHi = Color(0xFFFFF8D6),
            glowColor = Color(0xFFFFD97D),
            textColor = Color(0xFFFFF8E6)
        )
        FestivePhase.NONE -> PillColors(
            Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent, Color.White
        )
    }

    val shape = RoundedCornerShape(50)
    val density = LocalDensity.current.density
    val shimmerPx = shimmerPos * (250f * density)
    val haloAlpha = when (phase) {
        FestivePhase.FINAL_COUNTDOWN -> 0.24f + 0.22f * pulse
        FestivePhase.MERRY_CHRISTMAS -> 0.16f + 0.14f * pulse
        FestivePhase.ADVANCED_CHRISTMAS -> 0.14f + 0.12f * pulse
        else -> 0.12f + 0.10f * pulse
    }

    Box(
        modifier = modifier
            .drawBehind {
                // Soft ambient breathing glow halo hugging the pill border
                val pad = (3.8f + 2.2f * pulse).dp.toPx()
                drawRoundRect(
                    color = colors.glowColor.copy(alpha = haloAlpha),
                    topLeft = Offset(-pad, -pad * 0.7f),
                    size = Size(size.width + pad * 2f, size.height + pad * 1.4f),
                    cornerRadius = CornerRadius(size.height * 0.65f, size.height * 0.65f)
                )
            }
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(colors.bgStart, colors.bgEnd)))
            .border(
                width = if (phase == FestivePhase.FINAL_COUNTDOWN) 1.4.dp else 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(colors.borderBase, colors.borderHi, colors.borderBase),
                    start = Offset(shimmerPx - 56f * density, 0f),
                    end = Offset(shimmerPx + 56f * density, 28f * density)
                ),
                shape = shape
            )
    ) {
        // Rich internal shimmer, drifting bokeh dots & rim micro-sparkles
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = shimmerPos * w

            // Diagonal satin sheen sweep
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (phase == FestivePhase.MERRY_CHRISTMAS) 0.18f else 0.15f),
                        Color.Transparent
                    ),
                    start = Offset(cx - w * 0.24f, 0f),
                    end = Offset(cx + w * 0.24f, h)
                )
            )

            // Phase-specific ambient particles inside the pill
            when (phase) {
                FestivePhase.ADVANCED_CHRISTMAS -> {
                    val pts = listOf(0.18f, 0.34f, 0.56f, 0.79f, 0.92f)
                    pts.forEachIndexed { idx, fx ->
                        val dy = sin(drift + idx * 1.35f) * h * 0.18f
                        val py = (h * (0.28f + (idx % 2) * 0.42f) + dy).coerceIn(3f, h - 3f)
                        val tw = 0.28f + 0.62f * ((sin(drift * 1.5f + idx * 1.9f) + 1f) * 0.5f)
                        val col = if (idx % 2 == 0) Color(0xFFFFF3C6) else Color(0xFFC2F0FF)
                        drawCircle(color = col.copy(alpha = tw * 0.72f), radius = (1.0f + (idx % 2) * 0.45f).dp.toPx(), center = Offset(w * fx, py))
                    }
                }
                FestivePhase.MERRY_CHRISTMAS -> {
                    // Warm golden bokeh glow orbs drifting softly across emerald backdrop
                    val orbs = listOf(
                        Triple(0.24f, 0.30f, 5.5f),
                        Triple(0.45f, 0.74f, 4.2f),
                        Triple(0.68f, 0.28f, 6.0f),
                        Triple(0.84f, 0.66f, 4.8f),
                        Triple(0.93f, 0.36f, 3.2f)
                    )
                    orbs.forEachIndexed { idx, (fx, fy, rDp) ->
                        val ox = w * fx + cos(drift + idx * 1.1f) * 4.dp.toPx()
                        val oy = h * fy + sin(drift * 0.9f + idx * 1.7f) * 2.5.dp.toPx()
                        val oa = 0.08f + 0.14f * ((sin(drift * 1.4f + idx) + 1f) * 0.5f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFE599).copy(alpha = oa), Color.Transparent),
                                center = Offset(ox, oy),
                                radius = rDp.dp.toPx()
                            ),
                            radius = rDp.dp.toPx(),
                            center = Offset(ox, oy)
                        )
                    }
                }
                FestivePhase.FINAL_COUNTDOWN -> {
                    for (idx in 0 until 6) {
                        val prog = ((drift / (2f * PI.toFloat())) + idx * 0.17f) % 1f
                        val px = w * (0.12f + idx * 0.15f)
                        val py = h * (1.05f - prog * 1.15f)
                        val pa = sin(prog * PI.toFloat()).coerceIn(0f, 1f) * 0.75f
                        drawCircle(color = Color(0xFFFFEEAA).copy(alpha = pa), radius = 1.2.dp.toPx(), center = Offset(px, py))
                    }
                }
                else -> {
                    val pA = 0.28f + 0.52f * pulse
                    drawCircle(color = colors.borderHi.copy(alpha = pA * 0.65f), radius = 1.2.dp.toPx(), center = Offset(w * 0.88f, h * 0.30f))
                    drawCircle(color = colors.borderHi.copy(alpha = (0.85f - pA * 0.4f).coerceIn(0f, 1f) * 0.5f), radius = 0.9.dp.toPx(), center = Offset(w * 0.94f, h * 0.70f))
                }
            }
        }

        Row(
            modifier = Modifier.padding(
                horizontal = when (phase) {
                    FestivePhase.ADVANCED_CHRISTMAS -> 11.dp
                    FestivePhase.FINAL_COUNTDOWN -> 14.dp
                    else -> 13.dp
                },
                vertical = 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            FestiveMiniIcon(
                phase = phase,
                pulse = pulse,
                drift = drift,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = mainText,
                color = colors.textColor,
                fontSize = when (phase) {
                    FestivePhase.ADVANCED_CHRISTMAS -> 12.sp
                    FestivePhase.FINAL_COUNTDOWN -> 13.sp
                    else -> 13.sp
                },
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (countdownText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(Color(0x99F0CB72))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = countdownText,
                    color = if (phase == FestivePhase.FINAL_COUNTDOWN) Color(0xFFFFE69A) else Color(0xFFF5D88A),
                    fontSize = if (phase == FestivePhase.FINAL_COUNTDOWN) 14.sp else 12.5.sp,
                    fontWeight = if (phase == FestivePhase.FINAL_COUNTDOWN) FontWeight.Bold else FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FestiveMiniIcon(
    phase: FestivePhase,
    pulse: Float,
    drift: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val gold = Color(0xFFFFE28E)
        val warmGlow = Color(0xFFFFF4C8).copy(alpha = 0.25f + 0.34f * pulse)

        when (phase) {
            FestivePhase.ADVANCED_CHRISTMAS -> {
                drawCircle(color = warmGlow, radius = w * (0.36f + 0.12f * pulse), center = Offset(cx, cy))
                rotate(degrees = sin(drift) * 7f, pivot = Offset(cx, cy)) {
                    drawStarShape(cx, cy, w * 0.46f, w * 0.13f, 8, gold)
                }
                drawCircle(color = Color.White, radius = w * 0.09f, center = Offset(cx, cy))
            }
            FestivePhase.MERRY_CHRISTMAS -> {
                drawCircle(color = warmGlow, radius = w * (0.29f + 0.10f * pulse), center = Offset(cx, h * 0.16f))
                val tree = Path().apply {
                    moveTo(cx, h * 0.20f)
                    lineTo(w * 0.78f, h * 0.54f)
                    lineTo(w * 0.63f, h * 0.54f)
                    lineTo(w * 0.87f, h * 0.83f)
                    lineTo(w * 0.13f, h * 0.83f)
                    lineTo(w * 0.37f, h * 0.54f)
                    lineTo(w * 0.22f, h * 0.54f)
                    close()
                }
                drawPath(tree, color = Color(0xFFF3C862))
                drawRect(
                    color = Color(0xFF9C6D24),
                    topLeft = Offset(w * 0.43f, h * 0.83f),
                    size = Size(w * 0.14f, h * 0.14f)
                )
                // Mini softly blinking tree ornaments
                drawCircle(color = Color(0xFFFF6B6B).copy(alpha = 0.55f + 0.45f * pulse), radius = w * 0.065f, center = Offset(w * 0.42f, h * 0.48f))
                drawCircle(color = Color(0xFFFFFFFF).copy(alpha = 0.95f - 0.40f * pulse), radius = w * 0.06f, center = Offset(w * 0.58f, h * 0.64f))
                drawCircle(color = Color(0xFF8BE8FF).copy(alpha = 0.50f + 0.50f * ((sin(drift * 2f) + 1f) * 0.5f)), radius = w * 0.06f, center = Offset(w * 0.36f, h * 0.72f))
                drawStarShape(cx, h * 0.15f, w * 0.14f, w * 0.055f, 4, Color(0xFFFFF8D6))
            }
            FestivePhase.WELCOME_2027 -> {
                val r1 = w * (0.35f + 0.06f * pulse)
                val r2 = w * (0.22f + 0.06f * (1f - pulse))
                drawStarShape(w * 0.38f, h * 0.56f, r1, r1 * 0.26f, 4, gold)
                drawStarShape(w * 0.74f, h * 0.28f, r2, r2 * 0.26f, 4, Color(0xFFFFF6D6))
            }
            FestivePhase.FINAL_COUNTDOWN, FestivePhase.NEW_YEAR_FIREWORKS -> {
                drawCircle(color = warmGlow, radius = w * (0.40f + 0.10f * pulse), center = Offset(cx, cy))
                val colors = listOf(Color(0xFFFFE599), Color(0xFFFF9E80), Color(0xFF8BE8FF))
                for (i in 0 until 10) {
                    val ang = i * (2.0 * PI / 10.0)
                    val inner = w * 0.14f
                    val outer = w * (if (i % 2 == 0) 0.46f else 0.34f)
                    val sx = cx + cos(ang).toFloat() * inner
                    val sy = cy + sin(ang).toFloat() * inner
                    val ex = cx + cos(ang).toFloat() * outer
                    val ey = cy + sin(ang).toFloat() * outer
                    drawLine(
                        color = colors[i % colors.size],
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = (if (i % 2 == 0) 1.3f else 0.9f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = Color.White, radius = w * 0.09f, center = Offset(cx, cy))
            }
            FestivePhase.NONE -> {}
        }
    }
}

private fun DrawScope.drawStarShape(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    points: Int,
    color: Color
) {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val r = if (i % 2 == 0) outerR else innerR
        val ang = -PI / 2.0 + i * (PI / points)
        val x = cx + cos(ang).toFloat() * r
        val y = cy + sin(ang).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

internal class FireworkRocket(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val targetY: Float,
    val colorIndex: Int,
    val isWillow: Boolean,
    val scale: Float
)

internal class FireworkSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var sizePx: Float,
    val color: Color,
    val isWillow: Boolean,
    val twinkleSeed: Float
)

internal class BurstFlash(
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val maxRadius: Float,
    val color: Color
)

internal class SkyStar(
    val xFrac: Float,
    val yFrac: Float,
    val rDp: Float,
    val speed: Float,
    val phase: Float
)

class FireworksState {
    var frameTick by mutableLongStateOf(0L)
        private set

    internal var density: Float = 2.75f
    internal var screenW: Float = 0f
    internal var screenH: Float = 0f
    internal var timeSec: Float = 0f

    private val rng = Random(System.nanoTime())
    private var initialized = false
    private var launchCooldown = 0.22f
    private var finaleQueue = 0
    private var finaleTimer = 0f

    internal val rockets = ArrayList<FireworkRocket>(12)
    internal val sparks = ArrayList<FireworkSpark>(500)
    internal val flashes = ArrayList<BurstFlash>(12)
    internal val stars = ArrayList<SkyStar>(48)
    internal val scratchPaint = Paint().apply { isAntiAlias = true }
    internal var glowBlur: BlurMaskFilter? = null
    private var cachedBlurDensity = -1f

    private val palettes = arrayOf(
        arrayOf(Color(0xFFFFF3C4), Color(0xFFFFD56B), Color(0xFFE9A83B)),
        arrayOf(Color(0xFFFFE5DC), Color(0xFFFF9A8B), Color(0xFFE65C7A)),
        arrayOf(Color(0xFFE2FAFF), Color(0xFF7FE2FF), Color(0xFF4FB8E8)),
        arrayOf(Color(0xFFF3E7FF), Color(0xFFD2A6FF), Color(0xFFA276EA)),
        arrayOf(Color(0xFFFFF8DC), Color(0xFFF7DC8C), Color(0xFFFFB86C))
    )

    fun setDensity(d: Float) {
        if (d > 0.5f) {
            density = d
            if (abs(d - cachedBlurDensity) > 0.01f || glowBlur == null) {
                cachedBlurDensity = d
                glowBlur = BlurMaskFilter((14f * d).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            }
        }
    }

    fun setSize(w: Float, h: Float) {
        if (w > 40f && h > 40f) {
            screenW = w
            screenH = h
        }
    }

    fun triggerFinale() {
        finaleQueue = max(finaleQueue, 5)
        finaleTimer = 0f
    }

    fun launchAt(x: Float, y: Float) {
        if (screenW < 50f || screenH < 50f) return
        spawnBurst(x, y, rng.nextInt(palettes.size), rng.nextFloat() < 0.30f, 0.94f + rng.nextFloat() * 0.25f)
    }

    private fun initScene() {
        initialized = true
        stars.clear()
        repeat(46) {
            stars.add(
                SkyStar(
                    xFrac = rng.nextFloat(),
                    yFrac = rng.nextFloat() * 0.72f,
                    rDp = 0.65f + rng.nextFloat() * 1.15f,
                    speed = 0.8f + rng.nextFloat() * 2.1f,
                    phase = rng.nextFloat() * (PI * 2.0).toFloat()
                )
            )
        }
        spawnBurst(screenW * 0.20f, screenH * 0.09f, 0, false, 0.95f)
        spawnBurst(screenW * 0.82f, screenH * 0.14f, 1, true, 0.98f)
    }

    private fun launchAmbientRocket(customXFrac: Float? = null) {
        if (rockets.size >= 8 || screenW < 50f) return
        val roll = rng.nextFloat()
        val xFrac = customXFrac ?: when {
            roll < 0.35f -> 0.08f + rng.nextFloat() * 0.22f
            roll < 0.70f -> 0.70f + rng.nextFloat() * 0.22f
            else -> 0.28f + rng.nextFloat() * 0.44f
        }
        val targetY = screenH * when {
            roll < 0.55f -> 0.06f + rng.nextFloat() * 0.14f
            roll < 0.82f -> 0.24f + rng.nextFloat() * 0.14f
            else -> 0.48f + rng.nextFloat() * 0.12f
        }
        val sx = screenW * xFrac
        val sy = screenH * 0.98f
        val distY = (sy - targetY).coerceAtLeast(80f)
        val g = 210f * density
        val vyInit = -sqrt((2f * g * distY).coerceAtLeast(1f)) * (0.98f + rng.nextFloat() * 0.06f)
        rockets.add(
            FireworkRocket(
                x = sx,
                y = sy,
                vx = (rng.nextFloat() - 0.5f) * 28f * density,
                vy = vyInit,
                targetY = targetY,
                colorIndex = rng.nextInt(palettes.size),
                isWillow = rng.nextFloat() < 0.32f,
                scale = 0.80f + rng.nextFloat() * 0.44f
            )
        )
    }

    private fun spawnBurst(cx: Float, cy: Float, colorIdx: Int, isWillow: Boolean, scale: Float) {
        val pal = palettes[colorIdx % palettes.size]
        if (flashes.size < 10) {
            flashes.add(
                BurstFlash(
                    x = cx,
                    y = cy,
                    life = 0f,
                    maxLife = if (isWillow) 0.58f else 0.40f,
                    maxRadius = (46f + 24f * scale) * density,
                    color = pal[0]
                )
            )
        }
        val count = if (isWillow) 34 else 38
        if (sparks.size > 460) return
        val baseSpeed = (if (isWillow) 72f else 98f) * scale * density
        for (i in 0 until count) {
            val ang = (i.toFloat() / count) * (PI * 2.0).toFloat() + (rng.nextFloat() - 0.5f) * 0.14f
            val spdRing = if (i % 2 == 0) 1.0f else (0.58f + rng.nextFloat() * 0.25f)
            val spd = baseSpeed * spdRing * (0.85f + rng.nextFloat() * 0.28f)
            val col = when (i % 3) {
                0 -> pal[0]
                1 -> pal[1]
                else -> pal[2]
            }
            sparks.add(
                FireworkSpark(
                    x = cx,
                    y = cy,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    life = 0f,
                    maxLife = (if (isWillow) 1.68f else 1.18f) + rng.nextFloat() * 0.45f,
                    sizePx = (if (isWillow) 1.6f else 1.95f) * density * (0.85f + rng.nextFloat() * 0.35f),
                    color = col,
                    isWillow = isWillow,
                    twinkleSeed = rng.nextFloat() * 14f
                )
            )
        }
    }

    fun step(dtRaw: Float) {
        if (screenW < 50f || screenH < 50f) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        if (!initialized) initScene()
        timeSec += dt

        if (finaleQueue > 0) {
            finaleTimer -= dt
            if (finaleTimer <= 0f) {
                val spreadX = 0.12f + (5 - finaleQueue) * 0.19f
                launchAmbientRocket(spreadX.coerceIn(0.10f, 0.90f))
                finaleQueue--
                finaleTimer = 0.26f
            }
        } else {
            launchCooldown -= dt
            if (launchCooldown <= 0f) {
                launchAmbientRocket()
                if (rng.nextFloat() < 0.40f) {
                    launchAmbientRocket()
                }
                launchCooldown = 0.95f + rng.nextFloat() * 0.95f
            }
        }

        val rocketG = 210f * density
        for (i in rockets.size - 1 downTo 0) {
            val r = rockets[i]
            r.vy += rocketG * dt
            r.x += r.vx * dt
            r.y += r.vy * dt
            if (r.y <= r.targetY || r.vy >= -12f * density) {
                spawnBurst(r.x, r.y, r.colorIndex, r.isWillow, r.scale)
                rockets.removeAt(i)
            }
        }

        for (i in sparks.size - 1 downTo 0) {
            val s = sparks[i]
            s.life += dt
            val drag = if (s.isWillow) 1.65f else 1.25f
            val gravity = (if (s.isWillow) 72f else 52f) * density
            s.vx *= (1f - drag * dt).coerceAtLeast(0.75f)
            s.vy = s.vy * (1f - drag * dt).coerceAtLeast(0.75f) + gravity * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            if (s.life >= s.maxLife) sparks.removeAt(i)
        }

        for (i in flashes.size - 1 downTo 0) {
            val fl = flashes[i]
            fl.life += dt
            if (fl.life >= fl.maxLife) flashes.removeAt(i)
        }

        frameTick++
    }
}

@Composable
fun NewYearFireworksOverlay(
    state: FireworksState,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    state.setDensity(density)

    LaunchedEffect(state) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    state.step((nowNanos - lastNanos) / 1_000_000_000f)
                }
                lastNanos = nowNanos
            }
        }
    }

    Canvas(modifier = modifier) {
        val tick = state.frameTick
        if (tick < 0L) return@Canvas
        val w = size.width
        val h = size.height
        state.setSize(w, h)
        val d = state.density

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF040814), Color(0xFF0A1429), Color(0xFF101E3A), Color(0xFF172748))
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x28E9C46A), Color(0x10C48B54), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.14f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.5f, h * 0.14f)
        )

        for (i in 0 until state.stars.size) {
            val st = state.stars[i]
            val tw = 0.25f + 0.65f * ((sin(state.timeSec * st.speed + st.phase) + 1f) * 0.5f)
            drawCircle(color = Color(0xFFFFF7E1).copy(alpha = tw * 0.78f), radius = st.rDp * d, center = Offset(st.xFrac * w, st.yFrac * h))
        }

        val canvas = drawContext.canvas
        val fw = state.scratchPaint.asFrameworkPaint()
        fw.style = android.graphics.Paint.Style.FILL
        fw.maskFilter = state.glowBlur
        for (i in 0 until state.flashes.size) {
            val fl = state.flashes[i]
            val p = (fl.life / fl.maxLife).coerceIn(0f, 1f)
            val a = ((1f - p) * (1f - p) * 0.42f * 255f).toInt().coerceIn(0, 255)
            fw.color = android.graphics.Color.argb(
                a,
                (fl.color.red * 255f).toInt().coerceIn(0, 255),
                (fl.color.green * 255f).toInt().coerceIn(0, 255),
                (fl.color.blue * 255f).toInt().coerceIn(0, 255)
            )
            canvas.drawCircle(Offset(fl.x, fl.y), fl.maxRadius * (0.28f + 0.72f * p), state.scratchPaint)
        }
        fw.maskFilter = null

        for (i in 0 until state.rockets.size) {
            val r = state.rockets[i]
            val tx = r.x - r.vx * 0.085f
            val ty = r.y - r.vy * 0.085f
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xAAFFE299), Color.White),
                    start = Offset(tx, ty),
                    end = Offset(r.x, r.y)
                ),
                start = Offset(tx, ty),
                end = Offset(r.x, r.y),
                strokeWidth = 2.0f * d,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFFFFF8DC), radius = 2.2f * d, center = Offset(r.x, r.y))
        }

        for (i in 0 until state.sparks.size) {
            val s = state.sparks[i]
            val p = (s.life / s.maxLife).coerceIn(0f, 1f)
            val fade = (1f - p) * (1f - p * 0.5f)
            val flicker = if (p > 0.45f) 0.55f + 0.45f * abs(sin(state.timeSec * 22f + s.twinkleSeed)) else 1f
            val a = (fade * flicker).coerceIn(0f, 1f)
            if (a <= 0.02f) continue

            val trailDt = if (s.isWillow) 0.115f else 0.075f
            val tailX = s.x - s.vx * trailDt
            val tailY = s.y - s.vy * trailDt
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, s.color.copy(alpha = a * 0.78f)),
                    start = Offset(tailX, tailY),
                    end = Offset(s.x, s.y)
                ),
                start = Offset(tailX, tailY),
                end = Offset(s.x, s.y),
                strokeWidth = s.sizePx * (1f - p * 0.35f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = a * 0.90f),
                radius = (s.sizePx * 0.65f * (1f - p * 0.35f)).coerceAtLeast(0.6f),
                center = Offset(s.x, s.y)
            )
        }
    }
}
