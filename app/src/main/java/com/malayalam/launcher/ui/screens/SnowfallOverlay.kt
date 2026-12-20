package com.malayalam.launcher.ui.screens

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal class SnowFlake(
    var x: Float,
    var y: Float,
    var radius: Float,
    var vy: Float,
    var vxDrift: Float,
    var phase: Float,
    var swayFreq: Float,
    var swayAmp: Float,
    var layer: Int,
    var isCrystal: Boolean,
    var rot: Float,
    var rotSpeed: Float,
    var alpha: Float,
    var targetCard: Int
)

internal class SloughPuff(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var stretch: Float,
    var rot: Float,
    var rotSpeed: Float,
    var alpha: Float,
    var sourceCard: Int,
    var age: Float,
    var maxAge: Float,
    var delay: Float,
    var trailTimer: Float,
    val lobes: FloatArray
)

internal class MeltStream(
    var cardIndex: Int,
    var xFrac: Float,
    var width: Float,
    var len: Float,
    var maxLen: Float,
    var stretchSpeed: Float,
    var retractLen: Float,
    var phase: Int,
    var dropX: Float,
    var dropY: Float,
    var dropVx: Float,
    var dropVy: Float,
    var dropRadius: Float,
    var dropAlpha: Float,
    var trailAlpha: Float,
    var phaseSeed: Float
)

internal class PowderParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    var maxLife: Float
)

internal class SparklePoint(
    val xFrac: Float,
    val speed: Float,
    val phase: Float
)

internal class CardSnowBank(
    val binCount: Int
) {
    var rect: Rect = Rect.Zero
    var cornerRadiusDp: Float = 24f
    var cornerRadiusPx: Float = 66f
    var leftClearancePx: Float = 0f
    val bins = FloatArray(binCount)
    var sloughCooldown: Float = 0.8f
    var meltCooldown: Float = 1.6f
    val sparkles = Array(4) { i ->
        SparklePoint(
            xFrac = 0.14f + i * 0.24f + Random.nextFloat() * 0.08f,
            speed = 1.5f + Random.nextFloat() * 1.4f,
            phase = Random.nextFloat() * (PI * 2.0).toFloat()
        )
    }

    fun cornerDip(x: Float): Float {
        val r = cornerRadiusPx
        if (r <= 0f) return 0f
        val dxLeft = (rect.left + r) - x
        val dxRight = x - (rect.right - r)
        val dx = max(dxLeft, dxRight)
        if (dx <= 0f) return 0f
        val inside = (r * r - dx * dx).coerceAtLeast(0f)
        return r - sqrt(inside)
    }

    fun spanInset(): Float = cornerRadiusPx * 0.40f

    fun usableLeft(): Float = rect.left + max(spanInset(), leftClearancePx)

    fun usableRight(): Float = rect.right - spanInset()

    fun heightAtFrac(binF: Float): Float {
        val clamped = binF.coerceIn(0f, (binCount - 1).toFloat())
        val i0 = clamped.toInt().coerceIn(0, binCount - 2)
        val f = clamped - i0
        return bins[i0] * (1f - f) + bins[i0 + 1] * f
    }

    fun edgeTaperAtIndex(i: Int): Float {
        val t = i.toFloat() / (binCount - 1)
        val s = sin(t * PI.toFloat()).coerceAtLeast(0f)
        return min(1f, s * 2.6f)
    }
}

class SnowfallState {
    companion object {
        const val CARD_COUNT = 3
        const val BIN_COUNT = 44
        const val FLAKE_COUNT = 90
    }

    var frameTick by mutableLongStateOf(0L)
        private set

    internal var density: Float = 2.75f
    internal var screenW: Float = 0f
    internal var screenH: Float = 0f
    internal var timeSec: Float = 0f
    internal var currentWindPx: Float = 0f

    private var initialized = false
    private var rootX = 0f
    private var rootY = 0f
    private val rawLeft = FloatArray(CARD_COUNT)
    private val rawTop = FloatArray(CARD_COUNT)
    private val rawW = FloatArray(CARD_COUNT)
    private val rawH = FloatArray(CARD_COUNT)
    private val hasRaw = BooleanArray(CARD_COUNT)
    private var hasSantaHat = false
    private var hasHatRaw = false
    private var hatRawX = 0f
    private var hatRawY = 0f
    private var hatRawW = 0f
    private var hatRawH = 0f
    private val rng = Random(System.nanoTime())

    internal val banks = Array(CARD_COUNT) { CardSnowBank(BIN_COUNT) }
    internal val flakes = ArrayList<SnowFlake>(FLAKE_COUNT)
    internal val puffs = ArrayList<SloughPuff>(44)
    internal val streams = ArrayList<MeltStream>(28)
    internal val bursts = ArrayList<PowderParticle>(140)

    internal val scratchPath = Path()
    internal val scratchRimPath = Path()
    internal val scratchGlintPath = Path()
    internal val scratchPaint = Paint().apply { isAntiAlias = true }

    private var cachedBlurDensity = -1f
    internal var bankShadowBlur: BlurMaskFilter? = null
    internal var bankTightBlur: BlurMaskFilter? = null
    internal var streamShadowBlur: BlurMaskFilter? = null
    internal var puffSoftBlur: BlurMaskFilter? = null

    fun setDensity(d: Float) {
        if (d > 0.5f) {
            density = d
            ensureBlurFilters()
            syncCards()
        }
    }

    private fun ensureBlurFilters() {
        if (abs(density - cachedBlurDensity) < 0.01f && bankShadowBlur != null) return
        cachedBlurDensity = density
        bankShadowBlur = BlurMaskFilter((3.8f * density).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        bankTightBlur = BlurMaskFilter((1.5f * density).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        streamShadowBlur = BlurMaskFilter((2.2f * density).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        puffSoftBlur = BlurMaskFilter((2.3f * density).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
    }

    fun setScreenSize(w: Float, h: Float) {
        if (w > 40f && h > 40f) {
            screenW = w
            screenH = h
        }
    }

    fun setHasSantaHat(enabled: Boolean) {
        if (hasSantaHat != enabled) {
            hasSantaHat = enabled
            syncCards()
        }
    }

    fun updateRoot(coords: LayoutCoordinates) {
        if (!coords.isAttached) return
        val pos = coords.positionInRoot()
        rootX = pos.x
        rootY = pos.y
        syncCards()
    }

    fun updateHat(coords: LayoutCoordinates) {
        if (!coords.isAttached) return
        val pos = coords.positionInRoot()
        hatRawX = pos.x
        hatRawY = pos.y
        hatRawW = coords.size.width.toFloat()
        hatRawH = coords.size.height.toFloat()
        hasHatRaw = hatRawW > 20f && hatRawH > 20f
        syncCards()
    }

    fun updateCard(index: Int, coords: LayoutCoordinates, cornerRadiusDp: Float) {
        if (index !in 0 until CARD_COUNT || !coords.isAttached) return
        val pos = coords.positionInRoot()
        rawLeft[index] = pos.x
        rawTop[index] = pos.y
        rawW[index] = coords.size.width.toFloat()
        rawH[index] = coords.size.height.toFloat()
        hasRaw[index] = true
        banks[index].cornerRadiusDp = cornerRadiusDp
        syncCards()
    }

    private fun effectiveHatRect(): Rect {
        if (hasHatRaw) {
            val l = hatRawX - rootX
            val t = hatRawY - rootY
            return Rect(l, t, l + hatRawW, t + hatRawH)
        }
        val b0 = banks[0].rect
        if (b0.width < 40f) return Rect.Zero
        val l = b0.left - 22f * density
        val t = b0.top - 17f * density
        return Rect(l, t, l + 132f * density, t + 114f * density)
    }

    internal fun hatVisibilityAlpha(x: Float, y: Float): Float {
        if (!hasSantaHat) return 1f
        val hRect = effectiveHatRect()
        if (hRect.width < 20f || hRect.height < 20f) return 1f
        val hw = hRect.width
        val hh = hRect.height
        val lx = x - hRect.left
        val ly = y - hRect.top
        val fadePx = (7f * density).coerceAtLeast(1f)
        val pad = fadePx + 8f * density
        if (lx < -pad || lx > hw + pad || ly < -pad || ly > hh + pad) return 1f

        val d1 = ellipseMarginPx(lx, ly, hw * 0.53f, hh * 0.24f, hw * 0.36f, hh * 0.23f)
        val d2 = ellipseMarginPx(lx, ly, hw * 0.18f, hh * 0.50f, hw * 0.145f, hh * 0.35f)
        val d3 = segmentDistPx(lx, ly, hw * 0.22f, hh * 0.50f, hw * 0.87f, hh * 0.20f) - 14.5f * density
        val margin = min(d1, min(d2, d3))
        if (margin <= 0f) return 0f
        if (margin >= fadePx) return 1f
        val t = margin / fadePx
        return t * t * (3f - 2f * t)
    }

    private fun ellipseMarginPx(px: Float, py: Float, cx: Float, cy: Float, rx: Float, ry: Float): Float {
        val nx = (px - cx) / rx.coerceAtLeast(1f)
        val ny = (py - cy) / ry.coerceAtLeast(1f)
        return (sqrt(nx * nx + ny * ny) - 1f) * min(rx, ry)
    }

    private fun segmentDistPx(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = (abx * abx + aby * aby).coerceAtLeast(1f)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val dx = px - (ax + abx * t)
        val dy = py - (ay + aby * t)
        return sqrt(dx * dx + dy * dy)
    }

    private fun syncCards() {
        for (i in 0 until CARD_COUNT) {
            if (!hasRaw[i]) continue
            val l = rawLeft[i] - rootX
            val t = rawTop[i] - rootY
            banks[i].rect = Rect(l, t, l + rawW[i], t + rawH[i])
            banks[i].cornerRadiusPx = banks[i].cornerRadiusDp * density
        }
        if (hasSantaHat && banks[0].rect.width > 60f) {
            val hr = effectiveHatRect()
            val rawClear = if (hr.width > 20f) (hr.right - banks[0].rect.left) - 10f * density else 100f * density
            banks[0].leftClearancePx = rawClear.coerceIn(92f * density, banks[0].rect.width * 0.45f)
        } else {
            banks[0].leftClearancePx = 0f
        }
    }

    private fun makeFlake(index: Int, randomY: Boolean): SnowFlake {
        val layer = when {
            index < 34 -> 0
            index < 68 -> 1
            else -> 2
        }
        val rDp = when (layer) {
            0 -> 1.0f + rng.nextFloat() * 1.1f
            1 -> 1.9f + rng.nextFloat() * 1.5f
            else -> 3.0f + rng.nextFloat() * 2.0f
        }
        val vyDp = when (layer) {
            0 -> 20f + rng.nextFloat() * 16f
            1 -> 38f + rng.nextFloat() * 24f
            else -> 58f + rng.nextFloat() * 34f
        }
        val targetCard = if (layer == 0) {
            -1
        } else {
            val roll = rng.nextFloat()
            when {
                roll < 0.30f -> 0
                roll < 0.58f -> 1
                roll < 0.85f -> 2
                else -> -1
            }
        }
        return SnowFlake(
            x = rng.nextFloat() * screenW,
            y = if (randomY) rng.nextFloat() * screenH else -rng.nextFloat() * (48f * density) - 6f,
            radius = rDp * density,
            vy = vyDp * density,
            vxDrift = (rng.nextFloat() - 0.5f) * 12f * density,
            phase = rng.nextFloat() * (PI * 2.0).toFloat(),
            swayFreq = 0.65f + rng.nextFloat() * 1.35f,
            swayAmp = (7f + layer * 6f) * density,
            layer = layer,
            isCrystal = layer == 2 && rng.nextFloat() < 0.34f,
            rot = rng.nextFloat() * (PI * 2.0).toFloat(),
            rotSpeed = (rng.nextFloat() - 0.5f) * 1.25f,
            alpha = when (layer) {
                0 -> 0.36f + rng.nextFloat() * 0.20f
                1 -> 0.62f + rng.nextFloat() * 0.22f
                else -> 0.78f + rng.nextFloat() * 0.18f
            },
            targetCard = targetCard
        )
    }

    private fun initScene() {
        initialized = true
        ensureBlurFilters()
        flakes.clear()
        for (i in 0 until FLAKE_COUNT) {
            flakes.add(makeFlake(i, randomY = true))
        }
        for (c in 0 until CARD_COUNT) {
            val bank = banks[c]
            val p1 = rng.nextFloat() * 6f
            val p2 = rng.nextFloat() * 6f
            for (i in 0 until BIN_COUNT) {
                val t = i.toFloat() / (BIN_COUNT - 1)
                val wave = 2.4f + 1.1f * sin(t * 7f + p1) + 0.55f * cos(t * 15f + p2)
                bank.bins[i] = max(0.8f, wave) * density * bank.edgeTaperAtIndex(i)
            }
        }
    }

    private fun depositAt(bank: CardSnowBank, binF: Float, peakPx: Float) {
        val center = binF.toInt().coerceIn(0, BIN_COUNT - 1)
        val maxCapPx = 15.0f * density
        for (dk in -2..2) {
            val idx = center + dk
            if (idx !in 0 until BIN_COUNT) continue
            val weight = when (abs(dk)) {
                0 -> 1.0f
                1 -> 0.64f
                else -> 0.28f
            }
            val add = peakPx * weight * bank.edgeTaperAtIndex(idx)
            bank.bins[idx] = min(maxCapPx, bank.bins[idx] + add)
        }
    }

    private fun spawnPuff(ci: Int, x: Float, y: Float, vxInit: Float, delaySec: Float) {
        if (puffs.size >= 42) return
        val lobes = FloatArray(9)
        for (k in 0 until 3) {
            lobes[k * 3] = (rng.nextFloat() - 0.5f) * 1.15f
            lobes[k * 3 + 1] = (rng.nextFloat() - 0.5f) * 0.90f
            lobes[k * 3 + 2] = 0.58f + rng.nextFloat() * 0.44f
        }
        puffs.add(
            SloughPuff(
                x = x,
                y = y,
                vx = vxInit,
                vy = (12f + rng.nextFloat() * 18f) * density,
                radius = (2.6f + rng.nextFloat() * 1.9f) * density,
                stretch = 1.0f,
                rot = rng.nextFloat() * (PI * 2.0).toFloat(),
                rotSpeed = (rng.nextFloat() - 0.5f) * 2.2f,
                alpha = 0.88f,
                sourceCard = ci,
                age = 0f,
                maxAge = 2.6f + rng.nextFloat() * 1.3f,
                delay = delaySec,
                trailTimer = 0.03f,
                lobes = lobes
            )
        )
    }

    private fun spawnMeltStream(ci: Int, xFrac: Float) {
        if (streams.size >= 24) return
        val minFrac = if (ci == 0 && hasSantaHat) 0.08f else 0.06f
        val safeFrac = xFrac.coerceIn(minFrac, 0.94f)
        streams.add(
            MeltStream(
                cardIndex = ci,
                xFrac = safeFrac,
                width = (2.4f + rng.nextFloat() * 2.2f) * density,
                len = 1.2f * density,
                maxLen = (14f + rng.nextFloat() * 20f) * density,
                stretchSpeed = (9.5f + rng.nextFloat() * 9.5f) * density,
                retractLen = 0f,
                phase = 0,
                dropX = 0f,
                dropY = 0f,
                dropVx = 0f,
                dropVy = 0f,
                dropRadius = 0f,
                dropAlpha = 0f,
                trailAlpha = 0f,
                phaseSeed = rng.nextFloat() * (PI * 2.0).toFloat()
            )
        )
    }

    private fun spawnMist(x: Float, y: Float, vxBase: Float, vyBase: Float, count: Int, spreadDp: Float = 24f) {
        repeat(count) {
            if (bursts.size >= 136) return
            val ang = rng.nextFloat() * (PI * 2.0).toFloat()
            val spd = (6f + rng.nextFloat() * spreadDp) * density
            bursts.add(
                PowderParticle(
                    x = x + (rng.nextFloat() - 0.5f) * 4f * density,
                    y = y + (rng.nextFloat() - 0.5f) * 3f * density,
                    vx = vxBase + cos(ang) * spd * 0.7f,
                    vy = vyBase + sin(ang) * spd * 0.55f,
                    radius = (0.9f + rng.nextFloat() * 1.4f) * density,
                    life = 0f,
                    maxLife = 0.55f + rng.nextFloat() * 0.55f
                )
            )
        }
    }

    private fun triggerOverflow(ci: Int, bank: CardSnowBank, peakIdx: Int) {
        val x0 = bank.usableLeft()
        val span = (bank.usableRight() - x0).coerceAtLeast(1f)
        val frac = peakIdx.toFloat() / (BIN_COUNT - 1)
        val spawnX = x0 + frac * span
        val baseY = bank.rect.top + bank.cornerDip(spawnX) + 2.8f * density
        val spawnY = baseY - bank.bins[peakIdx] * 0.45f

        val targetFloor = 5.0f * density
        for (j in max(0, peakIdx - 5)..min(BIN_COUNT - 1, peakIdx + 5)) {
            val d = (abs(j - peakIdx) / 5.5f).coerceIn(0f, 1f)
            val bell = 0.5f * (1f + cos(d * PI.toFloat()))
            val excess = (bank.bins[j] - targetFloor).coerceAtLeast(0f)
            bank.bins[j] -= excess * 0.54f * bell
        }

        val puffCount = 3 + rng.nextInt(3)
        for (k in 0 until puffCount) {
            val ox = (rng.nextFloat() - 0.5f) * 20f * density
            val baseVx = if (ci == 0 && hasSantaHat && peakIdx < 6) {
                abs((rng.nextFloat() * 18f + 6f) * density)
            } else {
                (rng.nextFloat() - 0.5f) * 22f * density + currentWindPx * 0.25f
            }
            val delaySec = k * (0.06f + rng.nextFloat() * 0.055f)
            spawnPuff(ci, spawnX + ox, spawnY, baseVx, delaySec)
        }
        if (rng.nextFloat() < 0.72f) {
            spawnMeltStream(ci, frac + (rng.nextFloat() - 0.5f) * 0.08f)
        }
        spawnMist(spawnX, spawnY + 2f * density, currentWindPx * 0.2f, 4f * density, 7, 26f)
    }

    fun step(dtRaw: Float) {
        if (screenW < 50f || screenH < 50f) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        if (!initialized) initScene()

        timeSec += dt
        val wind = (sin(timeSec * 0.24f) * 16f + sin(timeSec * 0.61f + 1.2f) * 9f) * density
        currentWindPx = wind

        // 1. Falling snowflakes & swept collision with card snowbanks
        for (i in 0 until flakes.size) {
            val f = flakes[i]
            val prevY = f.y
            val vx = f.vxDrift + wind * (0.42f + f.layer * 0.34f) +
                sin(timeSec * f.swayFreq + f.phase) * f.swayAmp
            f.x += vx * dt
            f.y += f.vy * dt
            f.rot += f.rotSpeed * dt

            if (f.x < -18f * density) f.x = screenW + 16f * density
            if (f.x > screenW + 18f * density) f.x = -16f * density

            var landed = false
            val tc = f.targetCard
            if (tc in 0 until CARD_COUNT) {
                val bank = banks[tc]
                if (bank.rect.width > 40f && bank.rect.height > 20f) {
                    val x0 = bank.usableLeft()
                    val x1 = bank.usableRight()
                    if (f.x in x0..x1 && x1 - x0 > 20f) {
                        val binF = ((f.x - x0) / (x1 - x0)) * (BIN_COUNT - 1)
                        val surfY = bank.rect.top + bank.cornerDip(f.x) + 2.8f * density -
                            bank.heightAtFrac(binF)
                        if (prevY <= surfY + 5f * density && f.y >= surfY) {
                            depositAt(bank, binF, (0.76f + f.layer * 0.40f) * density)
                            landed = true
                        }
                    }
                }
            }

            if (landed || f.y > screenH + 22f * density) {
                flakes[i] = makeFlake(i, randomY = false)
            }
        }

        // 2. Card snowbank repose smoothing, melt streams & sloughing overflow
        val maxSlope = 1.45f * density
        for (c in 0 until CARD_COUNT) {
            val bank = banks[c]
            if (bank.rect.width < 40f || bank.rect.height < 20f) continue

            bank.sloughCooldown = (bank.sloughCooldown - dt).coerceAtLeast(0f)
            bank.meltCooldown = (bank.meltCooldown - dt).coerceAtLeast(0f)

            repeat(2) {
                for (i in 0 until BIN_COUNT - 1) {
                    val diff = bank.bins[i] - bank.bins[i + 1]
                    if (abs(diff) > maxSlope) {
                        val move = (diff - sign(diff) * maxSlope) * min(1f, dt * 4.5f) * 0.46f
                        bank.bins[i] -= move
                        bank.bins[i + 1] += move
                    }
                }
            }

            val edgeMax = 7.4f * density
            if (!(c == 0 && hasSantaHat) && bank.bins[0] > edgeMax) {
                bank.bins[0] -= (bank.bins[0] - edgeMax) * 0.45f
                spawnPuff(c, bank.usableLeft(), bank.rect.top + 8f * density, -14f * density, 0f)
            }
            if (bank.bins[BIN_COUNT - 1] > edgeMax) {
                bank.bins[BIN_COUNT - 1] -= (bank.bins[BIN_COUNT - 1] - edgeMax) * 0.45f
                spawnPuff(c, bank.usableRight(), bank.rect.top + 8f * density, 14f * density, 0f)
            }

            var highestIdx = 0
            var maxRatio = 0f
            for (i in 0 until BIN_COUNT) {
                val thresh = (10.5f * density) * (0.74f + 0.26f * bank.edgeTaperAtIndex(i))
                val ratio = bank.bins[i] / thresh
                if (ratio > maxRatio) {
                    maxRatio = ratio
                    highestIdx = i
                }
            }

            if (maxRatio >= 1.0f && bank.sloughCooldown <= 0f) {
                triggerOverflow(c, bank, highestIdx)
                bank.sloughCooldown = 1.05f + rng.nextFloat() * 0.70f
            } else if (maxRatio >= 0.48f && bank.meltCooldown <= 0f) {
                spawnMeltStream(c, highestIdx.toFloat() / (BIN_COUNT - 1))
                bank.meltCooldown = 1.75f + rng.nextFloat() * 1.9f
            }
        }

        // 3. Soft cascading snow puffs with wind drag and powder mist trails
        for (i in puffs.size - 1 downTo 0) {
            val pf = puffs[i]
            if (pf.delay > 0f) {
                pf.delay -= dt
                continue
            }
            val prevY = pf.y
            pf.age += dt
            pf.vy = min(145f * density, pf.vy + (88f * density - pf.vy * 0.46f) * dt)
            pf.vx += (wind * 0.36f + sin(timeSec * 2.4f + pf.rot) * 16f * density - pf.vx * 1.15f) * dt
            pf.x += pf.vx * dt
            pf.y += pf.vy * dt
            pf.rot += pf.rotSpeed * dt
            pf.radius += 0.9f * density * dt
            pf.stretch = (1f + (pf.vy / (145f * density)) * 0.42f).coerceIn(1f, 1.45f)

            pf.trailTimer -= dt
            if (pf.trailTimer <= 0f) {
                pf.trailTimer = 0.065f + rng.nextFloat() * 0.045f
                spawnMist(pf.x, pf.y - pf.radius * 0.4f, pf.vx * 0.15f, -6f * density, 1, 10f)
            }

            if (pf.age > pf.maxAge * 0.62f) {
                pf.alpha = (1f - (pf.age - pf.maxAge * 0.62f) / (pf.maxAge * 0.38f)).coerceIn(0f, 1f) * 0.88f
            }

            var hitLower = false
            for (ci in pf.sourceCard + 1 until CARD_COUNT) {
                val bank = banks[ci]
                if (bank.rect.width < 40f || bank.rect.height < 20f) continue
                val x0 = bank.usableLeft()
                val x1 = bank.usableRight()
                if (pf.x in x0..x1 && x1 - x0 > 20f) {
                    val binF = ((pf.x - x0) / (x1 - x0)) * (BIN_COUNT - 1)
                    val surfY = bank.rect.top + bank.cornerDip(pf.x) + 2.8f * density -
                        bank.heightAtFrac(binF)
                    if (prevY <= surfY + 6f * density && pf.y >= surfY) {
                        depositAt(bank, binF, 1.15f * density)
                        spawnMist(pf.x, surfY, pf.vx * 0.18f, -12f * density, 5, 24f)
                        hitLower = true
                        break
                    }
                }
            }

            if (hitLower || pf.y > screenH + 26f * density || pf.age >= pf.maxAge || pf.alpha <= 0.02f) {
                puffs.removeAt(i)
            }
        }

        // 4. Organic teardrop melt streams: stretch, pinch off, retract, and dissolve
        for (i in streams.size - 1 downTo 0) {
            val dr = streams[i]
            val bank = banks[dr.cardIndex]
            if (bank.rect.width < 40f) {
                streams.removeAt(i)
                continue
            }
            val x0 = bank.usableLeft()
            val span = (bank.usableRight() - x0).coerceAtLeast(1f)
            val rootX = x0 + dr.xFrac * span
            val binF = dr.xFrac * (BIN_COUNT - 1)
            val base = bank.rect.top + bank.cornerDip(rootX) + 2.8f * density
            val overhang = (bank.heightAtFrac(binF) * 0.28f).coerceIn(0.8f * density, 4.4f * density)
            val rootY = base + overhang * 0.45f

            if (dr.phase == 0) {
                val pRatio = (dr.len / dr.maxLen.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val easedSpeed = dr.stretchSpeed * (0.45f + pRatio * pRatio * 1.4f)
                dr.len += easedSpeed * dt
                if (dr.len >= dr.maxLen) {
                    dr.phase = 1
                    val swayOff = sin(dr.phaseSeed + dr.len * 0.045f) * 1.4f * density
                    dr.dropX = rootX + swayOff
                    dr.dropY = rootY + dr.len
                    dr.dropVx = wind * 0.12f
                    dr.dropVy = (16f + rng.nextFloat() * 14f) * density
                    dr.dropRadius = dr.width * 0.72f
                    dr.dropAlpha = 0.88f
                    dr.retractLen = dr.len * 0.46f
                    dr.trailAlpha = 0.28f
                }
            } else {
                dr.retractLen = max(0f, dr.retractLen - (dr.stretchSpeed * 1.9f) * dt)
                dr.trailAlpha = max(0f, dr.trailAlpha - dt * 0.26f)
                if (dr.dropAlpha > 0.02f) {
                    val prevDy = dr.dropY
                    dr.dropVy = min(210f * density, dr.dropVy + 150f * density * dt)
                    dr.dropVx += (wind * 0.10f - dr.dropVx * 0.8f) * dt
                    dr.dropX += dr.dropVx * dt
                    dr.dropY += dr.dropVy * dt
                    val dropDist = dr.dropY - rootY
                    if (dropDist > 85f * density) {
                        dr.dropAlpha = max(0f, dr.dropAlpha - dt * 2.2f)
                    }

                    for (ci in dr.cardIndex + 1 until CARD_COUNT) {
                        val lowBank = banks[ci]
                        if (lowBank.rect.width < 40f) continue
                        val lx0 = lowBank.usableLeft()
                        val lx1 = lowBank.usableRight()
                        if (dr.dropX in lx0..lx1 && lx1 - lx0 > 20f) {
                            val lBinF = ((dr.dropX - lx0) / (lx1 - lx0)) * (BIN_COUNT - 1)
                            val surfY = lowBank.rect.top + lowBank.cornerDip(dr.dropX) + 2.8f * density -
                                lowBank.heightAtFrac(lBinF)
                            if (prevDy <= surfY + 5f * density && dr.dropY >= surfY) {
                                spawnMist(dr.dropX, surfY, dr.dropVx * 0.15f, -10f * density, 4, 18f)
                                dr.dropAlpha = 0f
                                break
                            }
                        }
                    }

                    if (dr.dropY > screenH + 20f * density) {
                        dr.dropAlpha = 0f
                    }
                }

                if (dr.dropAlpha <= 0.02f && dr.retractLen <= 0.5f * density && dr.trailAlpha <= 0.02f) {
                    streams.removeAt(i)
                }
            }
        }

        // 5. Fine drifting powder mist
        for (i in bursts.size - 1 downTo 0) {
            val p = bursts[i]
            p.life += dt
            p.vy += (28f * density - p.vy * 0.9f) * dt
            p.vx += (wind * 0.18f - p.vx * 1.1f) * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.life >= p.maxLife) bursts.removeAt(i)
        }

        frameTick++
    }
}

@Composable
fun SnowfallOverlay(
    state: SnowfallState,
    modifier: Modifier = Modifier,
    hasSantaHat: Boolean = false
) {
    val density = LocalDensity.current.density
    val palette = LocalLauncherPalette.current
    val isDark = (palette.background.red * 0.299f +
        palette.background.green * 0.587f +
        palette.background.blue * 0.114f) < 0.45f

    state.setDensity(density)
    state.setHasSantaHat(hasSantaHat)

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
        state.setScreenSize(size.width, size.height)

        // Far background dust flakes
        for (i in 0 until state.flakes.size) {
            val f = state.flakes[i]
            if (f.layer == 0) {
                val hVis = state.hatVisibilityAlpha(f.x, f.y)
                if (hVis > 0.02f) drawSoftFlake(f, isDark, state.currentWindPx, state.density, hVis)
            }
        }

        // Organic curved melt streams & glistening falling teardrops
        drawMeltStreams(state, isDark)

        // Accumulated 3D snowcaps resting on each card top edge
        for (c in 0 until SnowfallState.CARD_COUNT) {
            val bank = state.banks[c]
            if (bank.rect.width > 40f && bank.rect.height > 20f) {
                drawSnowBank(state, bank, isDark)
            }
        }

        // Midground flakes
        for (i in 0 until state.flakes.size) {
            val f = state.flakes[i]
            if (f.layer == 1) {
                val hVis = state.hatVisibilityAlpha(f.x, f.y)
                if (hVis > 0.02f) drawSoftFlake(f, isDark, state.currentWindPx, state.density, hVis)
            }
        }

        // Soft irregular cascading snow puffs
        for (i in 0 until state.puffs.size) {
            val pf = state.puffs[i]
            if (pf.delay > 0f) continue
            val hVis = state.hatVisibilityAlpha(pf.x, pf.y)
            if (hVis <= 0.02f) continue
            drawSloughPuff(state, pf, isDark, hVis)
        }

        // Foreground bright flakes & delicate rotating 6-point crystals
        for (i in 0 until state.flakes.size) {
            val f = state.flakes[i]
            if (f.layer == 2) {
                val hVis = state.hatVisibilityAlpha(f.x, f.y)
                if (hVis > 0.02f) {
                    if (f.isCrystal) {
                        drawCrystalFlake(f, state.density, isDark, hVis)
                    } else {
                        drawSoftFlake(f, isDark, state.currentWindPx, state.density, hVis)
                    }
                }
            }
        }

        // Fine drifting powder mist trailing plumes and splashes
        for (i in 0 until state.bursts.size) {
            val p = state.bursts[i]
            val hVis = state.hatVisibilityAlpha(p.x, p.y)
            if (hVis <= 0.02f) continue
            val lifeRatio = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
            val a = lifeRatio * lifeRatio * 0.72f * hVis
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = a),
                        Color(0xFFEBF3FA).copy(alpha = a * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(p.x, p.y),
                    radius = (p.radius * 1.9f).coerceAtLeast(1f)
                ),
                radius = p.radius * 1.9f,
                center = Offset(p.x, p.y)
            )
        }
    }
}

private fun DrawScope.drawSoftFlake(
    f: SnowFlake,
    isDark: Boolean,
    windPx: Float,
    density: Float,
    alphaMul: Float = 1f
) {
    val flakeAlpha = f.alpha * alphaMul
    val haloColor = if (isDark) Color(0xFFBBD4EE) else Color(0xFF9EB9D4)
    val streak = (windPx / (32f * density)).coerceIn(-0.6f, 0.6f) * f.radius * 0.45f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = flakeAlpha),
                Color(0xFFF3F8FD).copy(alpha = flakeAlpha * 0.68f),
                haloColor.copy(alpha = flakeAlpha * 0.14f),
                Color.Transparent
            ),
            center = Offset(f.x - streak * 0.4f, f.y - f.radius * 0.15f),
            radius = (f.radius * 1.65f).coerceAtLeast(1f)
        ),
        radius = f.radius * 1.65f,
        center = Offset(f.x, f.y)
    )
}

private fun DrawScope.drawCrystalFlake(
    f: SnowFlake,
    density: Float,
    isDark: Boolean,
    alphaMul: Float = 1f
) {
    val crystalAlpha = f.alpha * alphaMul
    val core = Color.White.copy(alpha = crystalAlpha * 0.88f)
    val shadow = (if (isDark) Color(0xFF6B8CB0) else Color(0xFF8AA8C6))
        .copy(alpha = crystalAlpha * 0.24f)
    val strokeW = (0.62f + f.radius / (7.5f * density)).coerceIn(0.62f, 1.15f) * density
    val branchLen = f.radius * 0.36f

    for (k in 0 until 6) {
        val ang = f.rot + k * (PI / 3.0).toFloat()
        val dx = cos(ang)
        val dy = sin(ang)
        val ex = f.x + dx * f.radius
        val ey = f.y + dy * f.radius
        drawLine(
            color = shadow,
            start = Offset(f.x, f.y + 0.5f * density),
            end = Offset(ex, ey + 0.5f * density),
            strokeWidth = strokeW * 1.25f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = core,
            start = Offset(f.x, f.y),
            end = Offset(ex, ey),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val bx = f.x + dx * (f.radius * 0.58f)
        val by = f.y + dy * (f.radius * 0.58f)
        val a1 = ang + 0.82f
        val a2 = ang - 0.82f
        drawLine(
            color = core,
            start = Offset(bx, by),
            end = Offset(bx + cos(a1) * branchLen, by + sin(a1) * branchLen),
            strokeWidth = strokeW * 0.72f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = core,
            start = Offset(bx, by),
            end = Offset(bx + cos(a2) * branchLen, by + sin(a2) * branchLen),
            strokeWidth = strokeW * 0.72f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = core,
        radius = strokeW * 0.85f,
        center = Offset(f.x, f.y)
    )
}

private fun DrawScope.drawSloughPuff(
    state: SnowfallState,
    pf: SloughPuff,
    isDark: Boolean,
    visAlpha: Float
) {
    val d = state.density
    val puffAlpha = pf.alpha * visAlpha
    val cosR = cos(pf.rot)
    val sinR = sin(pf.rot)

    // Soft blurred shadow behind falling puff
    val canvas = drawContext.canvas
    val fw = state.scratchPaint.asFrameworkPaint()
    fw.style = android.graphics.Paint.Style.FILL
    fw.color = if (isDark) {
        android.graphics.Color.argb((72 * puffAlpha).toInt().coerceIn(0, 255), 5, 10, 22)
    } else {
        android.graphics.Color.argb((44 * puffAlpha).toInt().coerceIn(0, 255), 26, 52, 82)
    }
    fw.maskFilter = state.puffSoftBlur
    canvas.drawCircle(
        Offset(pf.x + 1.0f * d, pf.y + 2.4f * d),
        pf.radius * 1.15f,
        state.scratchPaint
    )
    fw.maskFilter = null

    val tintEdge = if (isDark) Color(0xFFAEC6DE) else Color(0xFFC2D5E8)
    for (k in 0 until 3) {
        val lx = pf.lobes[k * 3] * pf.radius * 0.65f
        val ly = pf.lobes[k * 3 + 1] * pf.radius * 0.65f * pf.stretch
        val rx = pf.x + lx * cosR - ly * sinR
        val ry = pf.y + lx * sinR + ly * cosR
        val lobeR = (pf.radius * pf.lobes[k * 3 + 2] * 1.15f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = puffAlpha * 0.94f),
                    Color(0xFFF0F6FC).copy(alpha = puffAlpha * 0.72f),
                    tintEdge.copy(alpha = puffAlpha * 0.34f),
                    Color.Transparent
                ),
                center = Offset(rx - lobeR * 0.2f, ry - lobeR * 0.25f),
                radius = lobeR
            ),
            radius = lobeR,
            center = Offset(rx, ry)
        )
    }
}

private fun DrawScope.drawSnowBank(
    state: SnowfallState,
    bank: CardSnowBank,
    isDark: Boolean
) {
    val d = state.density
    val n = bank.binCount
    val x0 = bank.usableLeft()
    val x1 = bank.usableRight()
    val span = x1 - x0
    if (span < 20f) return
    val step = span / (n - 1)

    val capPath = state.scratchPath
    val rimPath = state.scratchRimPath
    capPath.reset()
    rimPath.reset()

    var minTopY = Float.MAX_VALUE
    var maxBotY = Float.MIN_VALUE

    val xs = FloatArray(n)
    val topYs = FloatArray(n)
    val botYs = FloatArray(n)

    for (i in 0 until n) {
        val x = x0 + i * step
        val dip = bank.cornerDip(x)
        val hVal = bank.bins[i]
        val base = bank.rect.top + dip + 2.8f * d
        val overhang = (hVal * 0.28f).coerceIn(0.8f * d, 4.4f * d) +
            (sin(i * 0.85f) * 0.75f * d).coerceAtLeast(0f) * bank.edgeTaperAtIndex(i)
        val ty = base - hVal
        val by = base + overhang * bank.edgeTaperAtIndex(i)
        xs[i] = x
        topYs[i] = ty
        botYs[i] = by
        if (ty < minTopY) minTopY = ty
        if (by > maxBotY) maxBotY = by
    }

    capPath.moveTo(xs[0], botYs[0])
    capPath.quadraticBezierTo(
        xs[0] - 1.4f * d,
        (botYs[0] + topYs[0]) * 0.5f,
        xs[0] + step * 0.12f,
        topYs[0]
    )
    rimPath.moveTo(xs[0] + step * 0.12f, topYs[0])
    for (i in 1 until n - 1) {
        val mx = (xs[i] + xs[i + 1]) * 0.5f
        val my = (topYs[i] + topYs[i + 1]) * 0.5f
        capPath.quadraticBezierTo(xs[i], topYs[i], mx, my)
        rimPath.quadraticBezierTo(xs[i], topYs[i], mx, my)
    }
    capPath.quadraticBezierTo(xs[n - 1], topYs[n - 1], xs[n - 1], botYs[n - 1])
    for (i in n - 2 downTo 1) {
        val mx = (xs[i] + xs[i - 1]) * 0.5f
        val my = (botYs[i] + botYs[i - 1]) * 0.5f
        capPath.quadraticBezierTo(xs[i], botYs[i], mx, my)
    }
    capPath.close()

    // Two-pass ambient + tight contact shadows so snow sits realistically on the card edge
    val canvas = drawContext.canvas
    val fw = state.scratchPaint.asFrameworkPaint()
    fw.style = android.graphics.Paint.Style.FILL

    fw.color = if (isDark) {
        android.graphics.Color.argb(112, 4, 9, 20)
    } else {
        android.graphics.Color.argb(62, 26, 54, 86)
    }
    fw.maskFilter = state.bankShadowBlur
    canvas.save()
    canvas.translate(0f, 3.2f * d)
    canvas.drawPath(capPath, state.scratchPaint)
    canvas.restore()

    fw.color = if (isDark) {
        android.graphics.Color.argb(90, 4, 9, 20)
    } else {
        android.graphics.Color.argb(42, 24, 52, 84)
    }
    fw.maskFilter = state.bankTightBlur
    canvas.save()
    canvas.translate(0f, 1.3f * d)
    canvas.drawPath(capPath, state.scratchPaint)
    canvas.restore()
    fw.maskFilter = null

    val bottomTint = if (isDark) Color(0xFF9AB2CB) else Color(0xFFC1D4E7)
    drawPath(
        path = capPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF2F7FC), bottomTint),
            startY = minTopY,
            endY = max(minTopY + 1f, maxBotY)
        )
    )

    drawPath(
        path = rimPath,
        color = Color.White.copy(alpha = 0.96f),
        style = Stroke(width = 1.05f * d, cap = StrokeCap.Round)
    )

    if (!isDark) {
        fw.style = android.graphics.Paint.Style.STROKE
        fw.strokeWidth = 0.65f * d
        fw.color = android.graphics.Color.argb(64, 128, 158, 190)
        canvas.drawPath(capPath, state.scratchPaint)
    }

    for (sp in bank.sparkles) {
        val tw = sin(state.timeSec * sp.speed + sp.phase)
        if (tw > 0.78f) {
            val idx = ((sp.xFrac * (n - 1)).toInt()).coerceIn(2, n - 3)
            val a = ((tw - 0.78f) / 0.22f).coerceIn(0f, 1f) * 0.88f
            val r = (1.5f + a * 1.3f) * d
            drawCircle(
                color = Color.White.copy(alpha = a),
                radius = r,
                center = Offset(xs[idx], topYs[idx] + 1.4f * d)
            )
        }
    }
}

private fun DrawScope.drawMeltStreams(state: SnowfallState, isDark: Boolean) {
    val d = state.density
    val streamPath = state.scratchPath
    val glintPath = state.scratchGlintPath
    val canvas = drawContext.canvas
    val fw = state.scratchPaint.asFrameworkPaint()

    val shadowArgb = if (isDark) {
        android.graphics.Color.argb(92, 4, 9, 20)
    } else {
        android.graphics.Color.argb(52, 22, 48, 78)
    }
    val edgeTint = if (isDark) Color(0xFFB3CAE2) else Color(0xFFC6DAEC)

    for (i in 0 until state.streams.size) {
        val dr = state.streams[i]
        val bank = state.banks[dr.cardIndex]
        if (bank.rect.width < 40f) continue

        val x0 = bank.usableLeft()
        val span = (bank.usableRight() - x0).coerceAtLeast(1f)
        val rootX = x0 + dr.xFrac * span
        val binF = dr.xFrac * (SnowfallState.BIN_COUNT - 1)
        val base = bank.rect.top + bank.cornerDip(rootX) + 2.8f * d
        val overhang = (bank.heightAtFrac(binF) * 0.28f).coerceIn(0.8f * d, 4.4f * d)
        val rootY = base + overhang * 0.45f

        val hVisRoot = state.hatVisibilityAlpha(rootX, rootY)
        val activeLen = if (dr.phase == 0) dr.len else dr.retractLen

        // 1. Faint wet sheen trail left behind after teardrop pinches off
        if (dr.phase == 1 && dr.trailAlpha > 0.02f && hVisRoot > 0.02f) {
            val trailBot = rootY + dr.maxLen * 0.85f
            val trailSway = sin(dr.phaseSeed + dr.maxLen * 0.045f) * 1.4f * d
            streamPath.reset()
            streamPath.moveTo(rootX - dr.width * 0.34f, rootY)
            streamPath.quadraticBezierTo(rootX + trailSway * 0.5f, (rootY + trailBot) * 0.5f, rootX + trailSway, trailBot)
            drawPath(
                path = streamPath,
                color = (if (isDark) Color(0xFFD6E7F6) else Color.White).copy(alpha = dr.trailAlpha * hVisRoot),
                style = Stroke(width = (dr.width * 0.42f).coerceAtLeast(0.8f * d), cap = StrokeCap.Round)
            )
        }

        // 2. Curved meniscus-pinned teardrop melt stream clinging to card lip
        if (activeLen > 1.0f * d && hVisRoot > 0.02f) {
            val stretchP = if (dr.phase == 0) (activeLen / dr.maxLen.coerceAtLeast(1f)).coerceIn(0f, 1f) else 0.15f
            val swayOff = sin(dr.phaseSeed + activeLen * 0.045f) * 1.4f * d * stretchP
            val hx = rootX + swayOff
            val hy = rootY + activeLen
            val rootHalfW = (dr.width * (0.98f + 0.18f * (1f - stretchP))).coerceAtLeast(1.8f * d)
            val neckHalfW = (dr.width * (0.28f - 0.14f * stretchP)).coerceAtLeast(0.42f * d)
            val headR = if (dr.phase == 0) {
                dr.width * (0.46f + 0.24f * stretchP)
            } else {
                dr.width * (0.36f * (activeLen / (dr.maxLen * 0.46f + 1f)).coerceIn(0.25f, 1f))
            }

            streamPath.reset()
            streamPath.moveTo(rootX - rootHalfW, rootY - 1.1f * d)
            streamPath.cubicTo(
                rootX - rootHalfW * 0.52f, rootY + activeLen * 0.28f,
                hx - neckHalfW * 1.15f, rootY + activeLen * 0.62f,
                hx - headR * 0.90f, hy + headR * 0.05f
            )
            streamPath.cubicTo(
                hx - headR * 1.04f, hy + headR * 0.88f,
                hx - headR * 0.42f, hy + headR * 1.30f,
                hx, hy + headR * 1.30f
            )
            streamPath.cubicTo(
                hx + headR * 0.42f, hy + headR * 1.30f,
                hx + headR * 1.04f, hy + headR * 0.88f,
                hx + headR * 0.90f, hy + headR * 0.05f
            )
            streamPath.cubicTo(
                hx + neckHalfW * 1.15f, rootY + activeLen * 0.62f,
                rootX + rootHalfW * 0.52f, rootY + activeLen * 0.28f,
                rootX + rootHalfW, rootY - 1.1f * d
            )
            streamPath.close()

            fw.style = android.graphics.Paint.Style.FILL
            fw.color = shadowArgb
            fw.maskFilter = state.streamShadowBlur
            canvas.save()
            canvas.translate(0.8f * d, 1.8f * d)
            canvas.drawPath(streamPath, state.scratchPaint)
            canvas.restore()
            fw.maskFilter = null

            drawPath(
                path = streamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f * hVisRoot),
                        Color(0xFFEEF6FC).copy(alpha = 0.84f * hVisRoot),
                        edgeTint.copy(alpha = 0.78f * hVisRoot)
                    ),
                    startY = rootY - 1.1f * d,
                    endY = max(rootY + 1f, hy + headR * 1.30f)
                )
            )

            // Crisp translucent left-edge specular sheen on bulging teardrop bulb
            glintPath.reset()
            glintPath.moveTo(hx - headR * 0.46f, hy - headR * 0.08f)
            glintPath.quadraticBezierTo(
                hx - headR * 0.56f, hy + headR * 0.52f,
                hx - headR * 0.22f, hy + headR * 0.88f
            )
            drawPath(
                path = glintPath,
                color = Color.White.copy(alpha = 0.86f * hVisRoot),
                style = Stroke(width = (0.75f * d).coerceAtLeast(0.7f), cap = StrokeCap.Round)
            )
        }

        // 3. Detached falling pear-shaped translucent slush droplet
        if (dr.phase == 1 && dr.dropAlpha > 0.02f) {
            val hVisDrop = state.hatVisibilityAlpha(dr.dropX, dr.dropY)
            if (hVisDrop > 0.02f) {
                val da = dr.dropAlpha * hVisDrop
                val r = dr.dropRadius.coerceAtLeast(1.6f * d)
                val tailStretch = (1.35f + (dr.dropVy / (160f * d)) * 0.85f).coerceIn(1.3f, 2.3f)
                val tiltX = (-dr.dropVx * 0.015f).coerceIn(-0.45f, 0.45f) * r * tailStretch
                val dx = dr.dropX
                val dy = dr.dropY

                streamPath.reset()
                streamPath.moveTo(dx + tiltX, dy - r * tailStretch)
                streamPath.cubicTo(
                    dx + r * 0.32f, dy - r * 0.65f,
                    dx + r * 1.02f, dy + r * 0.15f,
                    dx + r * 0.86f, dy + r * 0.72f
                )
                streamPath.cubicTo(
                    dx + r * 0.68f, dy + r * 1.24f,
                    dx - r * 0.68f, dy + r * 1.24f,
                    dx - r * 0.86f, dy + r * 0.72f
                )
                streamPath.cubicTo(
                    dx - r * 1.02f, dy + r * 0.15f,
                    dx - r * 0.32f, dy - r * 0.65f,
                    dx + tiltX, dy - r * tailStretch
                )
                streamPath.close()

                fw.style = android.graphics.Paint.Style.FILL
                fw.color = android.graphics.Color.argb((48 * da).toInt().coerceIn(0, 255), 22, 48, 78)
                fw.maskFilter = state.streamShadowBlur
                canvas.save()
                canvas.translate(0.7f * d, 1.5f * d)
                canvas.drawPath(streamPath, state.scratchPaint)
                canvas.restore()
                fw.maskFilter = null

                drawPath(
                    path = streamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.80f * da),
                            Color(0xFFEAF3FB).copy(alpha = 0.76f * da),
                            edgeTint.copy(alpha = 0.82f * da)
                        ),
                        startY = dy - r * tailStretch,
                        endY = dy + r * 1.25f
                    )
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.90f * da),
                    radius = (r * 0.28f).coerceAtLeast(0.7f * d),
                    center = Offset(dx - r * 0.28f, dy + r * 0.42f)
                )
            }
        }
    }
}
