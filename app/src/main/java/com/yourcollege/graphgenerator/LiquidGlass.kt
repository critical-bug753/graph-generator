package com.yourcollege.graphgenerator

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Optical Liquid Glass surface modifier mirroring the Stitch `.liquid-glass` CSS spec:
 * translucent glass fill + inner top highlight sheen + diagonal specular rim gradient + soft shadow.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    fillColor: Color = LiquidColors.glassFill,
    shadowElevation: Dp = 10.dp
): Modifier {
    val lc = LiquidColors
    val rimBrush = Brush.linearGradient(
        colors = listOf(lc.rimTopLeft, lc.rimMid, lc.rimBottomRight)
    )
    val sheenColor = lc.sheenTop
    return this
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = if (lc.isDark) Color(0x66020617) else Color(0x241E40AF),
            spotColor = if (lc.isDark) Color(0x66020617) else Color(0x241E40AF)
        )
        .clip(shape)
        .background(fillColor, shape)
        .drawWithContent {
            drawContent()
            // Subtle inner top specular highlight sheen
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, sheenColor, Color.Transparent)
                ),
                start = Offset(size.width * 0.08f, 1f),
                end = Offset(size.width * 0.92f, 1f),
                strokeWidth = 1.5f
            )
        }
        .border(width = 1.dp, brush = rimBrush, shape = shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    fillColor: Color = LiquidColors.glassFill,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val base = modifier.liquidGlass(shape = shape, fillColor = fillColor)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(modifier = clickable.padding(contentPadding), content = content)
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = modifier
            .size(size)
            .liquidGlass(shape = CircleShape, shadowElevation = 6.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Detached floating Liquid Glass bottom navigation dock hovering 12dp above bottom edge.
 */
data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun FloatingGlassNavDock(
    items: List<GlassNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lc = LiquidColors
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    shape = RoundedCornerShape(999.dp),
                    fillColor = lc.dockFill,
                    shadowElevation = 16.dp
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val tint = if (selected) {
                    if (lc.isDark) cs.onSurface else cs.primary
                } else {
                    cs.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            if (selected) {
                                Modifier
                                    .shadow(8.dp, RoundedCornerShape(999.dp), ambientColor = lc.activeNavGlow, spotColor = lc.activeNavGlow)
                                    .background(lc.activeNavFill, RoundedCornerShape(999.dp))
                            } else Modifier
                        )
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            color = tint,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Living Cartesian Engineering Graph Paper + Animated Curve Particles
// (Direct native Compose port of the Stitch bg-graphs-canvas engine)
// ------------------------------------------------------------------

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
    val trail = 0.58f + Random.nextFloat() * 0.22f
    val startX = if (randomStart) 0.15f + Random.nextFloat() * 0.7f else if (dir == 1) 0f else 1f
    return CurveParticle(
        type = Random.nextInt(6),
        dir = dir,
        xFrac = startX,
        speedFrac = 0.13f + Random.nextFloat() * 0.10f,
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

@Composable
fun MathGraphBackground(modifier: Modifier = Modifier) {
    val lc = LiquidColors
    val cs = MaterialTheme.colorScheme
    val particles = remember { mutableListOf(newParticle(true), newParticle(true), newParticle(true)) }
    var frameClock by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastMs = 0L
        var spawnAcc = 0f
        while (true) {
            withInfiniteAnimationFrameMillis { ms ->
                val dt = if (lastMs == 0L) 0.016f else ((ms - lastMs) / 1000f).coerceAtMost(0.05f)
                lastMs = ms
                spawnAcc += dt
                if (spawnAcc >= 2.2f && particles.size < 6) {
                    spawnAcc = 0f
                    particles.add(newParticle(false))
                }
                val iter = particles.iterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.xFrac += p.dir * p.speedFrac * dt
                    val done = (p.dir == 1 && p.xFrac - p.trailFrac > 1.1f) ||
                        (p.dir == -1 && p.xFrac + p.trailFrac < -0.1f)
                    if (done) iter.remove()
                }
                frameClock = ms / 1000f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(cs.background, cs.surfaceContainer.copy(alpha = 0.72f))
                )
            )
    ) {
        // Subtle ambient corner orbs behind the grid for optical depth
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameClock so Canvas redraws smoothly every frame
            val tick = frameClock
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.48f

            if (lc.isDark) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x2E254BFF), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.12f),
                        radius = w * 0.75f
                    ),
                    center = Offset(w * 0.12f, h * 0.12f),
                    radius = w * 0.75f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x2400E5FF), Color.Transparent),
                        center = Offset(w * 0.9f, h * 0.35f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * 0.9f, h * 0.35f),
                    radius = w * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x267C3AED), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.88f),
                        radius = w * 0.7f
                    ),
                    center = Offset(w * 0.25f, h * 0.88f),
                    radius = w * 0.7f
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x66B9D8FF), Color.Transparent),
                        center = Offset(w * 0.15f, h * 0.12f),
                        radius = w * 0.75f
                    ),
                    center = Offset(w * 0.15f, h * 0.12f),
                    radius = w * 0.75f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x55B2F5EA), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.38f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * 0.88f, h * 0.38f),
                    radius = w * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x55DDD6FE), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.88f),
                        radius = w * 0.7f
                    ),
                    center = Offset(w * 0.22f, h * 0.88f),
                    radius = w * 0.7f
                )
            }

            // Cartesian graph paper (minor + major grid)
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

            // Dashed center Cartesian axes
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f)
            drawLine(lc.axisDash, Offset(0f, cy), Offset(w, cy), 2f, pathEffect = dash)
            drawLine(lc.axisDash, Offset(cx, 0f), Offset(cx, h), 2f, pathEffect = dash)

            // Animated glowing mathematical curve trails
            if (tick >= 0f) {
                val steps = 32
                val alphaScale = if (lc.isDark) 1f else 0.75f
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
                                color = p.color.copy(alpha = frac * frac * 0.65f * alphaScale),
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
                            color = p.color.copy(alpha = 0.24f * alphaScale),
                            radius = p.radius * 2.4f,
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
