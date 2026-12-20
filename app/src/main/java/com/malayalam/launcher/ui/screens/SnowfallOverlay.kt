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

internal class SnowClump(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var alpha: Float,
    var sourceCard: Int,
    var age: Float,
    var maxAge: Float
)

internal class SnowDrip(
    var cardIndex: Int,
    var xFrac: Float,
    var width: Float,
    var len: Float,
    var maxLen: Float,
    var speed: Float,
    var phase: Int,
    var dropOffsetY: Float,
    var alpha: Float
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
    var avalancheCooldown: Float = 0.6f
    var dripCooldown: Float = 2.0f
    val sparkles = Array(4) { i ->
        SparklePoint(
            xFrac = 0.14f + i * 0.24f + Random.nextFloat() * 0.08f,
            speed = 1.6f + Random.nextFloat() * 1.4f,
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
        const val FLAKE_COUNT = 92
    }

    var frameTick by mutableLongStateOf(0L)
        private set

    internal var density: Float = 2.75f
    internal var screenW: Float = 0f
    internal var screenH: Float = 0f
    internal var timeSec: Float = 0f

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
    internal val clumps = ArrayList<SnowClump>(48)
    internal val drips = ArrayList<SnowDrip>(36)
    internal val bursts = ArrayList<PowderParticle>(72)

    internal val scratchPath = Path()
    internal val scratchRimPath = Path()
    internal val scratchPaint = Paint().apply { isAntiAlias = true }

    fun setDensity(d: Float) {
        if (d > 0.5f) {
            density = d
            syncCards()
        }
    }

    fun setScreenSize(w: Float, h: Float) {
        if (w > 40f && h > 40f) {
            screenW = w
            screenH = h
        }
    }

    fun updateRoot(coords: LayoutCoordinates) {
        if (!coords.isAttached) return
        val pos = coords.positionInRoot()
        rootX = pos.x
        rootY = pos.y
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

    fun setHasSantaHat(enabled: Boolean) {
        if (hasSantaHat != enabled) {
            hasSantaHat = enabled
            syncCards()
        }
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
            index < 32 -> 0
            index < 68 -> 1
            else -> 2
        }
        val rDp = when (layer) {
            0 -> 1.1f + rng.nextFloat() * 1.1f
            1 -> 2.0f + rng.nextFloat() * 1.6f
            else -> 3.4f + rng.nextFloat() * 2.2f
        }
        val vyDp = when (layer) {
            0 -> 24f + rng.nextFloat() * 18f
            1 -> 44f + rng.nextFloat() * 26f
            else -> 68f + rng.nextFloat() * 36f
        }
        val targetCard = if (layer == 0) {
            -1
        } else {
            val roll = rng.nextFloat()
            when {
                roll < 0.30f -> 0
                roll < 0.58f -> 1
                roll < 0.84f -> 2
                else -> -1
            }
        }
        return SnowFlake(
            x = rng.nextFloat() * screenW,
            y = if (randomY) rng.nextFloat() * screenH else -rng.nextFloat() * (48f * density) - 6f,
            radius = rDp * density,
            vy = vyDp * density,
            vxDrift = (rng.nextFloat() - 0.5f) * 14f * density,
            phase = rng.nextFloat() * (PI * 2.0).toFloat(),
            swayFreq = 0.7f + rng.nextFloat() * 1.4f,
            swayAmp = (8f + layer * 6f) * density,
            layer = layer,
            isCrystal = layer == 2 && rng.nextFloat() < 0.42f,
            rot = rng.nextFloat() * (PI * 2.0).toFloat(),
            rotSpeed = (rng.nextFloat() - 0.5f) * 1.5f,
            alpha = when (layer) {
                0 -> 0.42f + rng.nextFloat() * 0.22f
                1 -> 0.70f + rng.nextFloat() * 0.20f
                else -> 0.86f + rng.nextFloat() * 0.14f
            },
            targetCard = targetCard
        )
    }

    private fun initScene() {
        initialized = true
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
                val wave = 1.6f + 0.85f * sin(t * 7f + p1) + 0.45f * cos(t * 15f + p2)
                bank.bins[i] = max(0.5f, wave) * density * bank.edgeTaperAtIndex(i)
            }
        }
    }

    private fun depositAt(bank: CardSnowBank, binF: Float, peakPx: Float) {
        val center = binF.toInt().coerceIn(0, BIN_COUNT - 1)
        val maxCapPx = 15.5f * density
        for (dk in -2..2) {
            val idx = center + dk
            if (idx !in 0 until BIN_COUNT) continue
            val weight = when (abs(dk)) {
                0 -> 1.0f
                1 -> 0.62f
                else -> 0.26f
            }
            val add = peakPx * weight * bank.edgeTaperAtIndex(idx)
            bank.bins[idx] = min(maxCapPx, bank.bins[idx] + add)
        }
    }

    private fun spawnClump(ci: Int, x: Float, y: Float, vxInit: Float) {
        if (clumps.size >= 46) return
        clumps.add(
            SnowClump(
                x = x,
                y = y,
                vx = vxInit,
                vy = (18f + rng.nextFloat() * 24f) * density,
                radius = (2.7f + rng.nextFloat() * 2.1f) * density,
                alpha = 0.94f,
                sourceCard = ci,
                age = 0f,
                maxAge = 3.2f + rng.nextFloat() * 1.4f
            )
        )
    }

    private fun spawnDrip(ci: Int, xFrac: Float) {
        if (drips.size >= 34) return
        drips.add(
            SnowDrip(
                cardIndex = ci,
                xFrac = xFrac.coerceIn(0.06f, 0.94f),
                width = (2.6f + rng.nextFloat() * 2.6f) * density,
                len = 1.5f * density,
                maxLen = (15f + rng.nextFloat() * 22f) * density,
                speed = (16f + rng.nextFloat() * 18f) * density,
                phase = 0,
                dropOffsetY = 0f,
                alpha = 0.90f
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, count: Int) {
        repeat(count) {
            if (bursts.size >= 70) return
            val ang = -PI.toFloat() * rng.nextFloat()
            val spd = (18f + rng.nextFloat() * 44f) * density
            bursts.add(
                PowderParticle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd * 0.65f,
                    radius = (1.1f + rng.nextFloat() * 1.4f) * density,
                    life = 0f,
                    maxLife = 0.45f + rng.nextFloat() * 0.35f
                )
            )
        }
    }

    private fun triggerOverflow(ci: Int, bank: CardSnowBank, peakIdx: Int) {
        val x0 = bank.usableLeft()
        val span = (bank.usableRight() - x0).coerceAtLeast(1f)
        val frac = peakIdx.toFloat() / (BIN_COUNT - 1)
        val spawnX = x0 + frac * span
        val baseY = bank.rect.top + bank.cornerDip(spawnX) + 3.0f * density
        val spawnY = baseY - bank.bins[peakIdx] * 0.55f

        val targetFloor = 5.4f * density
        for (j in max(0, peakIdx - 4)..min(BIN_COUNT - 1, peakIdx + 4)) {
            val d = abs(j - peakIdx) / 4.5f
            val factor = (1f - d * d).coerceAtLeast(0f)
            val excess = (bank.bins[j] - targetFloor).coerceAtLeast(0f)
            bank.bins[j] -= excess * 0.58f * factor
        }

        val clumpCount = 2 + rng.nextInt(3)
        for (k in 0 until clumpCount) {
            val ox = (rng.nextFloat() - 0.5f) * 18f * density
            spawnClump(ci, spawnX + ox, spawnY, if (ci == 0 && hasSantaHat && peakIdx < 6) abs((rng.nextFloat() - 0.2f) * 22f * density) else (rng.nextFloat() - 0.5f) * 28f * density)
        }
        spawnDrip(ci, frac)
        if (rng.nextFloat() < 0.65f) {
            spawnDrip(ci, frac + (rng.nextFloat() - 0.5f) * 0.14f)
        }
        spawnBurst(spawnX, spawnY + 2f * density, 5)
    }

    fun step(dtRaw: Float) {
        if (screenW < 50f || screenH < 50f) return
        val dt = dtRaw.coerceIn(0f, 0.05f)
        if (!initialized) initScene()

        timeSec += dt
        val wind = (sin(timeSec * 0.28f) * 16f + sin(timeSec * 0.73f + 1.4f) * 8f) * density

        // 1. Falling snowflakes & swept collision with card snowbanks
        for (i in 0 until flakes.size) {
            val f = flakes[i]
            val prevY = f.y
            val vx = f.vxDrift + wind * (0.45f + f.layer * 0.35f) +
                sin(timeSec * f.swayFreq + f.phase) * f.swayAmp
            f.x += vx * dt
            f.y += f.vy * dt
            f.rot += f.rotSpeed * dt

            if (f.x < -16f * density) f.x = screenW + 14f * density
            if (f.x > screenW + 16f * density) f.x = -14f * density

            var landed = false
            val tc = f.targetCard
            if (tc in 0 until CARD_COUNT) {
                val bank = banks[tc]
                if (bank.rect.width > 40f && bank.rect.height > 20f) {
                    val x0 = bank.usableLeft()
                    val x1 = bank.usableRight()
                    if (f.x in x0..x1 && x1 - x0 > 20f) {
                        val binF = ((f.x - x0) / (x1 - x0)) * (BIN_COUNT - 1)
                        val surfY = bank.rect.top + bank.cornerDip(f.x) + 3.0f * density -
                            bank.heightAtFrac(binF)
                        if (prevY <= surfY + 5f * density && f.y >= surfY) {
                            val peakAdd = (0.72f + f.layer * 0.36f) * density
                            depositAt(bank, binF, peakAdd)
                            landed = true
                        }
                    }
                }
            }

            if (landed || f.y > screenH + 20f * density) {
                flakes[i] = makeFlake(i, randomY = false)
            }
        }

        // 2. Card snowbank repose smoothing & overflow slide-off
        val maxSlope = 1.55f * density
        for (c in 0 until CARD_COUNT) {
            val bank = banks[c]
            if (bank.rect.width < 40f || bank.rect.height < 20f) continue

            bank.avalancheCooldown = (bank.avalancheCooldown - dt).coerceAtLeast(0f)
            bank.dripCooldown = (bank.dripCooldown - dt).coerceAtLeast(0f)

            repeat(2) {
                for (i in 0 until BIN_COUNT - 1) {
                    val diff = bank.bins[i] - bank.bins[i + 1]
                    if (abs(diff) > maxSlope) {
                        val move = (diff - sign(diff) * maxSlope) * min(1f, dt * 4.5f) * 0.45f
                        bank.bins[i] -= move
                        bank.bins[i + 1] += move
                    }
                }
            }

            // Edge roll-off at rounded left/right shoulders
            val edgeMax = 7.4f * density
            if (!(c == 0 && hasSantaHat) && bank.bins[0] > edgeMax) {
                bank.bins[0] -= (bank.bins[0] - edgeMax) * 0.5f
                spawnClump(c, bank.usableLeft(), bank.rect.top + 8f * density, -16f * density)
            }
            if (bank.bins[BIN_COUNT - 1] > edgeMax) {
                bank.bins[BIN_COUNT - 1] -= (bank.bins[BIN_COUNT - 1] - edgeMax) * 0.5f
                spawnClump(c, bank.usableRight(), bank.rect.top + 8f * density, 16f * density)
            }

            var highestIdx = 0
            var maxRatio = 0f
            for (i in 0 until BIN_COUNT) {
                val thresh = (11.2f * density) * (0.72f + 0.28f * bank.edgeTaperAtIndex(i))
                val ratio = bank.bins[i] / thresh
                if (ratio > maxRatio) {
                    maxRatio = ratio
                    highestIdx = i
                }
            }

            if (maxRatio >= 1.0f && bank.avalancheCooldown <= 0f) {
                triggerOverflow(c, bank, highestIdx)
                bank.avalancheCooldown = 0.90f + rng.nextFloat() * 0.55f
            } else if (maxRatio >= 0.62f && bank.dripCooldown <= 0f) {
                spawnDrip(c, highestIdx.toFloat() / (BIN_COUNT - 1))
                bank.dripCooldown = 1.9f + rng.nextFloat() * 2.2f
            }
        }

        // 3. Falling avalanche clumps
        val gravity = 165f * density
        for (i in clumps.size - 1 downTo 0) {
            val cl = clumps[i]
            val prevY = cl.y
            cl.age += dt
            cl.vy = min(230f * density, cl.vy + gravity * dt)
            cl.vx += wind * 0.14f * dt
            cl.x += cl.vx * dt
            cl.y += cl.vy * dt
            if (cl.age > cl.maxAge * 0.65f) {
                cl.alpha = (1f - (cl.age - cl.maxAge * 0.65f) / (cl.maxAge * 0.35f)).coerceIn(0f, 1f)
            }

            var hitLower = false
            for (ci in cl.sourceCard + 1 until CARD_COUNT) {
                val bank = banks[ci]
                if (bank.rect.width < 40f || bank.rect.height < 20f) continue
                val x0 = bank.usableLeft()
                val x1 = bank.usableRight()
                if (cl.x in x0..x1 && x1 - x0 > 20f) {
                    val binF = ((cl.x - x0) / (x1 - x0)) * (BIN_COUNT - 1)
                    val surfY = bank.rect.top + bank.cornerDip(cl.x) + 3.0f * density -
                        bank.heightAtFrac(binF)
                    if (prevY <= surfY + 6f * density && cl.y >= surfY) {
                        depositAt(bank, binF, 1.5f * density)
                        spawnBurst(cl.x, surfY, 4)
                        hitLower = true
                        break
                    }
                }
            }

            if (hitLower || cl.y > screenH + 24f * density || cl.age >= cl.maxAge || cl.alpha <= 0.02f) {
                clumps.removeAt(i)
            }
        }

        // 4. Oozing wet-snow drips sliding down card face
        for (i in drips.size - 1 downTo 0) {
            val dr = drips[i]
            if (dr.phase == 0) {
                dr.len += dr.speed * dt
                if (dr.len >= dr.maxLen) {
                    dr.phase = 1
                }
            } else {
                dr.dropOffsetY += (dr.speed * 1.45f) * dt
                dr.alpha -= dt * 0.95f
                dr.len = max(0f, dr.len - dr.speed * 0.45f * dt)
            }
            if (dr.alpha <= 0.02f || dr.dropOffsetY > 48f * density) {
                drips.removeAt(i)
            }
        }

        // 5. Powder bursts
        for (i in bursts.size - 1 downTo 0) {
            val p = bursts[i]
            p.life += dt
            p.vy += 65f * density * dt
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
                if (hVis > 0.02f) drawSoftFlake(f, isDark, hVis)
            }
        }

        // Accumulated 3D snowcaps resting on each card top edge
        for (c in 0 until SnowfallState.CARD_COUNT) {
            val bank = state.banks[c]
            if (bank.rect.width > 40f && bank.rect.height > 20f) {
                drawSnowBank(state, bank, isDark)
            }
        }

        // Melting / sliding snow drips trickling down front edge of cards
        drawSnowDrips(state, isDark)

        // Midground flakes
        for (i in 0 until state.flakes.size) {
            val f = state.flakes[i]
            if (f.layer == 1) {
                val hVis = state.hatVisibilityAlpha(f.x, f.y)
                if (hVis > 0.02f) drawSoftFlake(f, isDark, hVis)
            }
        }

        // Overflow avalanche clumps
        for (i in 0 until state.clumps.size) {
            val cl = state.clumps[i]
            val hVis = state.hatVisibilityAlpha(cl.x, cl.y)
            if (hVis <= 0.02f) continue
            val clAlpha = cl.alpha * hVis
            val edgeTint = if (isDark) Color(0xFFB5CCE3) else Color(0xFFC2D5E8)
            drawCircle(
                color = (if (isDark) Color(0xFF0A1424) else Color(0xFF28486B))
                    .copy(alpha = 0.18f * clAlpha),
                radius = cl.radius * 1.05f,
                center = Offset(cl.x + 1.0f * state.density, cl.y + 2.2f * state.density)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = clAlpha),
                        Color(0xFFF0F6FC).copy(alpha = clAlpha),
                        edgeTint.copy(alpha = clAlpha * 0.9f)
                    ),
                    center = Offset(cl.x - cl.radius * 0.25f, cl.y - cl.radius * 0.3f),
                    radius = (cl.radius * 1.25f).coerceAtLeast(1f)
                ),
                radius = cl.radius,
                center = Offset(cl.x, cl.y)
            )
        }

        // Foreground bright flakes & rotating 6-point crystals
        for (i in 0 until state.flakes.size) {
            val f = state.flakes[i]
            if (f.layer == 2) {
                val hVis = state.hatVisibilityAlpha(f.x, f.y)
                if (hVis > 0.02f) {
                    if (f.isCrystal) {
                        drawCrystalFlake(f, state.density, isDark, hVis)
                    } else {
                        drawSoftFlake(f, isDark, hVis)
                    }
                }
            }
        }

        // Powder puffs when clumps break loose or hit lower cards
        for (i in 0 until state.bursts.size) {
            val p = state.bursts[i]
            val hVis = state.hatVisibilityAlpha(p.x, p.y)
            if (hVis <= 0.02f) continue
            val a = (1f - p.life / p.maxLife).coerceIn(0f, 1f) * 0.85f * hVis
            drawCircle(
                color = Color.White.copy(alpha = a),
                radius = p.radius,
                center = Offset(p.x, p.y)
            )
        }
    }
}

private fun DrawScope.drawSoftFlake(f: SnowFlake, isDark: Boolean, alphaMul: Float = 1f) {
    val baseA = f.alpha * alphaMul
    val haloColor = if (isDark) Color(0xFFBBD4EE) else Color(0xFF9EB9D4)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = baseA),
                Color(0xFFF2F7FC).copy(alpha = baseA * 0.72f),
                haloColor.copy(alpha = baseA * 0.14f),
                Color.Transparent
            ),
            center = Offset(f.x, f.y),
            radius = (f.radius * 1.55f).coerceAtLeast(1f)
        ),
        radius = f.radius * 1.55f,
        center = Offset(f.x, f.y)
    )
}

private fun DrawScope.drawCrystalFlake(f: SnowFlake, density: Float, isDark: Boolean, alphaMul: Float = 1f) {
    val baseA = f.alpha * alphaMul
    val core = Color.White.copy(alpha = baseA)
    val shadow = (if (isDark) Color(0xFF6B8CB0) else Color(0xFF8AA8C6))
        .copy(alpha = baseA * 0.35f)
    val strokeW = (0.75f + f.radius / (6.5f * density)).coerceIn(0.75f, 1.35f) * density
    val branchLen = f.radius * 0.38f

    for (k in 0 until 6) {
        val ang = f.rot + k * (PI / 3.0).toFloat()
        val dx = cos(ang)
        val dy = sin(ang)
        val ex = f.x + dx * f.radius
        val ey = f.y + dy * f.radius
        drawLine(
            color = shadow,
            start = Offset(f.x, f.y + 0.6f * density),
            end = Offset(ex, ey + 0.6f * density),
            strokeWidth = strokeW * 1.3f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = core,
            start = Offset(f.x, f.y),
            end = Offset(ex, ey),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val bx = f.x + dx * (f.radius * 0.60f)
        val by = f.y + dy * (f.radius * 0.60f)
        val a1 = ang + 0.82f
        val a2 = ang - 0.82f
        drawLine(
            color = core,
            start = Offset(bx, by),
            end = Offset(bx + cos(a1) * branchLen, by + sin(a1) * branchLen),
            strokeWidth = strokeW * 0.78f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = core,
            start = Offset(bx, by),
            end = Offset(bx + cos(a2) * branchLen, by + sin(a2) * branchLen),
            strokeWidth = strokeW * 0.78f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = core,
        radius = strokeW * 0.9f,
        center = Offset(f.x, f.y)
    )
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
        val base = bank.rect.top + dip + 3.0f * d
        val overhang = (hVal * 0.24f).coerceIn(0.6f * d, 3.8f * d) +
            (sin(i * 0.92f) * 0.65f * d).coerceAtLeast(0f) * bank.edgeTaperAtIndex(i)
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
        xs[0] - 1.5f * d,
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

    // Soft ambient contact shadow cast onto the card surface below the snow lip
    val canvas = drawContext.canvas
    val fw = state.scratchPaint.asFrameworkPaint()
    fw.style = android.graphics.Paint.Style.FILL
    fw.color = if (isDark) {
        android.graphics.Color.argb(115, 5, 10, 22)
    } else {
        android.graphics.Color.argb(66, 28, 56, 88)
    }
    fw.maskFilter = BlurMaskFilter((3.6f * d).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
    canvas.save()
    canvas.translate(0f, 3.0f * d)
    canvas.drawPath(capPath, state.scratchPaint)
    canvas.restore()
    fw.maskFilter = null

    // 3-stop luminous snowcap gradient
    val bottomTint = if (isDark) Color(0xFF9EB4CC) else Color(0xFFC4D6E8)
    drawPath(
        path = capPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F6FB), bottomTint),
            startY = minTopY,
            endY = max(minTopY + 1f, maxBotY)
        )
    )

    // Crisp icy upper crest rim
    drawPath(
        path = rimPath,
        color = Color.White.copy(alpha = 0.95f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.1f * d,
            cap = StrokeCap.Round
        )
    )

    // Delicate underside frosty contour so snow pops clearly on pale cards
    if (!isDark) {
        fw.style = android.graphics.Paint.Style.STROKE
        fw.strokeWidth = 0.7f * d
        fw.color = android.graphics.Color.argb(72, 130, 160, 192)
        canvas.drawPath(capPath, state.scratchPaint)
    }

    // Subtle glints sparkling across the snow crest
    for (sp in bank.sparkles) {
        val tw = sin(state.timeSec * sp.speed + sp.phase)
        if (tw > 0.78f) {
            val idx = ((sp.xFrac * (n - 1)).toInt()).coerceIn(2, n - 3)
            val a = ((tw - 0.78f) / 0.22f).coerceIn(0f, 1f) * 0.9f
            val r = (1.6f + a * 1.4f) * d
            drawCircle(
                color = Color.White.copy(alpha = a),
                radius = r,
                center = Offset(xs[idx], topYs[idx] + 1.4f * d)
            )
        }
    }
}

private fun DrawScope.drawSnowDrips(state: SnowfallState, isDark: Boolean) {
    val d = state.density
    val shadowColor = if (isDark) Color(0xFF0A1424) else Color(0xFF33567D)
    val bodyEnd = if (isDark) Color(0xFFBACFE4) else Color(0xFFD0DFEE)
    for (i in 0 until state.drips.size) {
        val dr = state.drips[i]
        val bank = state.banks[dr.cardIndex]
        if (bank.rect.width < 40f) continue
        val x0 = bank.usableLeft()
        val x = x0 + dr.xFrac * (bank.usableRight() - x0)
        val startY = bank.rect.top + bank.cornerDip(x) + 4.0f * d
        val endY = startY + dr.len

        if (dr.len > 1f * d) {
            drawLine(
                color = shadowColor.copy(alpha = 0.16f * dr.alpha),
                start = Offset(x + 0.6f * d, startY + 1.2f * d),
                end = Offset(x + 0.6f * d, endY + 1.4f * d),
                strokeWidth = dr.width * 1.15f,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = dr.alpha),
                        bodyEnd.copy(alpha = dr.alpha * 0.92f)
                    ),
                    startY = startY,
                    endY = max(startY + 1f, endY)
                ),
                start = Offset(x, startY),
                end = Offset(x, endY),
                strokeWidth = dr.width,
                cap = StrokeCap.Round
            )
        }

        val beadY = if (dr.phase == 0) endY else endY + dr.dropOffsetY
        val beadR = dr.width * if (dr.phase == 0) 0.62f else 0.72f
        drawCircle(
            color = shadowColor.copy(alpha = 0.18f * dr.alpha),
            radius = beadR,
            center = Offset(x + 0.6f * d, beadY + 1.2f * d)
        )
        drawCircle(
            color = Color.White.copy(alpha = dr.alpha),
            radius = beadR,
            center = Offset(x, beadY)
        )
    }
}
