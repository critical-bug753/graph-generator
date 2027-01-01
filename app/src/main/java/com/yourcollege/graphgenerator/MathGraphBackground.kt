package com.yourcollege.graphgenerator

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private data class CurveParticle(
    val type: Int,
    var dir: Int,
    var xFrac: Float,
    val speedFrac: Float,
    val trailFrac: Float,
    val radius: Float,
    val color: Color,
    val yOffsetFrac: Float,
    val m: Float,
    val b: Float,
    val a: Float,
    val amp: Float,
    val freq: Float,
    val phase: Float
)

private val BgPalette = listOf(
    Color(0xFF7C9AFF), // periwinkle
    Color(0xFF2EF2D4), // cyan-mint
    Color(0xFFC4B5FD), // violet
    Color(0xFFFDA4AF), // coral
    Color(0xFF38BDF8), // sky
    Color(0xFFFCD34D), // amber
    Color(0xFF34D399)  // emerald
)

private fun newParticle(randomStart: Boolean): CurveParticle {
    val dir = if (Random.nextBoolean()) 1 else -1
    val trail = 1.05f + Random.nextFloat() * 0.35f
    val startX = if (randomStart) 0.25f + Random.nextFloat() * 0.50f else if (dir == 1) -0.05f else 1.05f
    return CurveParticle(
        type = Random.nextInt(6),
        dir = dir,
        xFrac = startX,
        speedFrac = 0.72f + Random.nextFloat() * 0.22f,
        trailFrac = trail,
        radius = 8f + Random.nextFloat() * 5f,
        color = BgPalette[Random.nextInt(BgPalette.size)],
        yOffsetFrac = -0.34f + Random.nextFloat() * 0.68f,
        m = -1.2f + Random.nextFloat() * 2.4f,
        b = -0.5f + Random.nextFloat() * 1.0f,
        a = (0.35f + Random.nextFloat() * 0.7f) * if (Random.nextBoolean()) 1f else -1f,
        amp = 70f + Random.nextFloat() * 130f,
        freq = 1.1f + Random.nextFloat() * 1.3f,
        phase = Random.nextFloat() * (Math.PI * 2).toFloat()
    )
}

private fun evalParticleY(p: CurveParticle, px: Float, cx: Float, cy: Float, h: Float): Float {
    val scale = 150f
    val nx = (px - cx) / scale
    val y0 = cy + p.yOffsetFrac * h
    return when (p.type) {
        0 -> y0 - (p.m * nx + p.b) * scale * 0.5f
        1 -> y0 - (p.a * nx * nx + p.b * nx) * scale * 0.3f
        2 -> y0 - sin(nx * p.freq + p.phase) * p.amp
        3 -> y0 - cos(nx * p.freq + p.phase) * p.amp
        4 -> y0 - (p.a * 0.4f * nx * nx * nx - p.b * nx) * scale * 0.32f
        else -> y0 - (exp((p.a * 0.6f * nx).coerceIn(-2.2f, 1.9f)) - 1f) * 65f
    }
}

/**
 * Pure Cartesian engineering graph paper with 1–2 calm animated glowing curve trails
 * spawning once every ~2 seconds. Recorded into `PrismalGlassLayer` so Liquid Glass
 * surfaces refract the live background.
 */
@Composable
fun MathGraphBackground(modifier: Modifier = Modifier) {
    val lc = LiquidColors
    val cs = MaterialTheme.colorScheme
    val particles = remember { mutableListOf(newParticle(true)) }
    var frameClock by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastMs = 0L
        var spawnAcc = 0f
        while (true) {
            withInfiniteAnimationFrameMillis { ms ->
                val dt = if (lastMs == 0L) 0.016f else ((ms - lastMs) / 1000f).coerceAtMost(0.05f)
                lastMs = ms
                spawnAcc += dt
                if (spawnAcc >= 2.0f && particles.size < 2) {
                    spawnAcc = 0f
                    particles.add(newParticle(false))
                }
                val iter = particles.iterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.xFrac += p.dir * p.speedFrac * dt
                    val done = (p.dir == 1 && p.xFrac - p.trailFrac > 1.08f) ||
                        (p.dir == -1 && p.xFrac + p.trailFrac < -0.08f)
                    if (done) iter.remove()
                }
                frameClock = ms / 1000f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = frameClock
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.48f

            val minor = 24.dp.toPx()
            val major = minor * 5f
            var gx = 0f
            while (gx <= w) {
                drawLine(lc.gridLineMinor, Offset(gx, 0f), Offset(gx, h), 1f)
                gx += minor
            }
            var gy = 0f
            while (gy <= h) {
                drawLine(lc.gridLineMinor, Offset(0f, gy), Offset(w, gy), 1f)
                gy += minor
            }
            gx = 0f
            while (gx <= w) {
                drawLine(lc.gridLine, Offset(gx, 0f), Offset(gx, h), 1.2f)
                gx += major
            }
            gy = 0f
            while (gy <= h) {
                drawLine(lc.gridLine, Offset(0f, gy), Offset(w, gy), 1.2f)
                gy += major
            }

            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f)
            drawLine(lc.axisDash, Offset(0f, cy), Offset(w, cy), 2f, pathEffect = dash)
            drawLine(lc.axisDash, Offset(cx, 0f), Offset(cx, h), 2f, pathEffect = dash)

            if (tick >= 0f) {
                val steps = 48
                val alphaScale = if (lc.isDark) 1f else 0.78f
                particles.forEach { p ->
                    val headX = p.xFrac * w
                    val trailPx = p.trailFrac * w
                    val tailX = headX - p.dir * trailPx
                    var prevX = tailX
                    var prevY = evalParticleY(p, prevX, cx, cy, h)
                    for (s in 1..steps) {
                        val frac = s.toFloat() / steps
                        val sx = tailX + p.dir * trailPx * frac
                        val sy = evalParticleY(p, sx, cx, cy, h)
                        if (abs(sy - prevY) < h * 0.45f) {
                            drawLine(
                                color = p.color.copy(alpha = frac * frac * 0.78f * alphaScale),
                                start = Offset(prevX, prevY),
                                end = Offset(sx, sy),
                                strokeWidth = (1.6f + frac * 3.2f),
                                cap = StrokeCap.Round
                            )
                        }
                        prevX = sx
                        prevY = sy
                    }
                    val headY = evalParticleY(p, headX, cx, cy, h)
                    if (headY > -40f && headY < h + 40f) {
                        drawCircle(
                            color = p.color.copy(alpha = 0.28f * alphaScale),
                            radius = p.radius * 2.5f,
                            center = Offset(headX, headY)
                        )
                        drawCircle(
                            color = p.color.copy(alpha = 0.95f * alphaScale),
                            radius = p.radius,
                            center = Offset(headX, headY)
                        )
                    }
                }
            }
        }
    }
}
