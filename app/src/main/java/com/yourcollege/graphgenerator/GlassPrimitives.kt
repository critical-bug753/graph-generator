package com.yourcollege.graphgenerator

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.styropyr0.prismal.PrismalBackdrop
import com.styropyr0.prismal.PrismalGlass
import com.styropyr0.prismal.PrismalGlassPipeline
import com.styropyr0.prismal.components.LocalPrismalParentGlassLayer
import com.styropyr0.prismal.depth.PrismalDepthInset
import com.styropyr0.prismal.depth.PrismalDepthShadow
import com.styropyr0.prismal.drawPrismalGlass
import com.styropyr0.prismal.effects.applyPrismalGlassEffects
import com.styropyr0.prismal.interactive.PrismalPressRipple
import com.styropyr0.prismal.shapes.PrismalCapsule
import com.styropyr0.prismal.shapes.PrismalRoundedRectangle
import com.styropyr0.prismal.shapes.PrismalRoundedRectangularShape
import com.styropyr0.prismal.sources.PrismalGlassLayer
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import com.styropyr0.prismal.specular.PrismalSpecular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

// ------------------------------------------------------------------
// PrismalAGSL Liquid Glass runtime locals & hardware tier engine
// ------------------------------------------------------------------

val LocalPrismalBackdrop = compositionLocalOf<PrismalBackdrop?> { null }
val LocalPrismalSupported = staticCompositionLocalOf { false }
val LocalPrismalPipeline = staticCompositionLocalOf { PrismalGlass.pipeline }

internal fun resolvePrismalShape(shape: Shape, density: Density): Shape {
    if (shape is PrismalRoundedRectangularShape) return shape
    if (shape === CircleShape) return PrismalCapsule()
    if (shape is RoundedCornerShape) {
        val probe = shape.topStart.toPx(Size(1000f, 1000f), density)
        if (probe >= 450f) return PrismalCapsule()
        val cornerDp = (probe / density.density).dp
        return PrismalRoundedRectangle(cornerDp)
    }
    return shape
}

internal fun resolvePrismalSurfaceTint(
    baseColor: Color,
    isDark: Boolean,
    pipeline: PrismalGlassPipeline
): Color {
    if (baseColor.alpha <= 0.02f) return Color.Transparent
    if (baseColor.alpha < 0.45f) {
        return baseColor.copy(alpha = (baseColor.alpha * 1.15f).coerceAtMost(0.34f))
    }
    val targetAlpha = when (pipeline) {
        PrismalGlassPipeline.Legacy -> if (isDark) 0.62f else 0.56f
        PrismalGlassPipeline.Standard -> if (isDark) 0.52f else 0.46f
        PrismalGlassPipeline.Liquid -> if (isDark) 0.36f else 0.30f
    }
    return baseColor.copy(alpha = targetAlpha.coerceAtMost(baseColor.alpha))
}

@Stable
private class LegacyBlurredBackdrop(
    private val sourceLayer: PrismalGlassLayer
) : PrismalBackdrop {

    var blurredBitmap by mutableStateOf<ImageBitmap?>(null)
    var stageCoordinates by mutableStateOf<LayoutCoordinates?>(null)

    override val isCoordinatesDependent: Boolean = true

    override fun readSamplingState() {
        sourceLayer.readSamplingState()
        blurredBitmap
    }

    override fun DrawScope.drawPrismalGlass(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val bmp = blurredBitmap
        val stageCoords = stageCoordinates
        if (bmp == null || coordinates == null || stageCoords == null || !stageCoords.isAttached || !coordinates.isAttached) {
            with(sourceLayer) {
                drawPrismalGlass(density, coordinates, layerBlock)
            }
            return
        }
        val offset = try {
            stageCoords.localPositionOf(coordinates, Offset.Zero)
        } catch (_: Exception) {
            coordinates.positionInWindow() - stageCoords.positionInWindow()
        }
        val stageSize = stageCoords.size
        if (stageSize.width <= 0 || stageSize.height <= 0) return

        withTransform({
            translate(-offset.x, -offset.y)
        }) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset.Zero,
                dstSize = stageSize,
                filterQuality = FilterQuality.High
            )
        }
    }
}

private fun fastBoxBlurArgb(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    if (width <= 1 || height <= 1 || radius < 1) return pixels
    val temp = IntArray(pixels.size)
    val out = IntArray(pixels.size)
    val div = radius * 2 + 1

    for (y in 0 until height) {
        val rowOffset = y * width
        var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
        for (k in -radius..radius) {
            val px = pixels[rowOffset + k.coerceIn(0, width - 1)]
            aSum += (px ushr 24) and 0xFF
            rSum += (px ushr 16) and 0xFF
            gSum += (px ushr 8) and 0xFF
            bSum += px and 0xFF
        }
        for (x in 0 until width) {
            temp[rowOffset + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            val addPx = pixels[rowOffset + (x + radius + 1).coerceIn(0, width - 1)]
            val remPx = pixels[rowOffset + (x - radius).coerceIn(0, width - 1)]
            aSum += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
            rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
            gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
            bSum += (addPx and 0xFF) - (remPx and 0xFF)
        }
    }

    for (x in 0 until width) {
        var rSum = 0; var gSum = 0; var bSum = 0; var aSum = 0
        for (k in -radius..radius) {
            val px = temp[k.coerceIn(0, height - 1) * width + x]
            aSum += (px ushr 24) and 0xFF
            rSum += (px ushr 16) and 0xFF
            gSum += (px ushr 8) and 0xFF
            bSum += px and 0xFF
        }
        for (y in 0 until height) {
            out[y * width + x] = ((aSum / div) shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            val addPx = temp[(y + radius + 1).coerceIn(0, height - 1) * width + x]
            val remPx = temp[(y - radius).coerceIn(0, height - 1) * width + x]
            aSum += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
            rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
            gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
            bSum += (addPx and 0xFF) - (remPx and 0xFF)
        }
    }
    return out
}

@Composable
fun LiquidGlassBackdropStage(
    modifier: Modifier = Modifier,
    backgroundContent: @Composable BoxScope.() -> Unit,
    overlayContent: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val activePipeline = PrismalGlass.pipeline
    val supported = remember(view.isInEditMode, activePipeline) {
        !view.isInEditMode &&
            view.isHardwareAccelerated &&
            PrismalGlass.isSupported()
    }

    if (!supported) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), content = backgroundContent)
            CompositionLocalProvider(
                LocalPrismalSupported provides false,
                LocalPrismalPipeline provides activePipeline,
                LocalPrismalBackdrop provides null,
                LocalPrismalParentGlassLayer provides null
            ) {
                Box(modifier = Modifier.fillMaxSize(), content = overlayContent)
            }
        }
        return
    }

    key(activePipeline) {
        val stageBackdrop = rememberPrismalGlassLayer()
        val useLegacyBlur = activePipeline == PrismalGlassPipeline.Legacy
        val legacyBlurredBackdrop = remember(useLegacyBlur, stageBackdrop) {
            if (useLegacyBlur) LegacyBlurredBackdrop(stageBackdrop) else null
        }

        if (useLegacyBlur && legacyBlurredBackdrop != null) {
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val downsampleLayer = rememberGraphicsLayer()
            LaunchedEffect(stageBackdrop, density, layoutDirection) {
                var delayMs = 80L
                while (isActive) {
                    try {
                        val src = stageBackdrop.graphicsLayer
                        val srcSize = src.size
                        if (srcSize.width > 16 && srcSize.height > 16) {
                            val sampleW = (srcSize.width / 8).coerceIn(48, 160)
                            val sampleH = (srcSize.height / 8).coerceIn(48, 340)
                            val sampleSize = IntSize(sampleW, sampleH)
                            downsampleLayer.record(density, layoutDirection, sampleSize) {
                                scale(
                                    scaleX = sampleW.toFloat() / srcSize.width.toFloat(),
                                    scaleY = sampleH.toFloat() / srcSize.height.toFloat(),
                                    pivot = Offset.Zero
                                ) {
                                    drawLayer(src)
                                }
                            }
                            val captured = downsampleLayer.toImageBitmap()
                            val argb = IntArray(sampleW * sampleH)
                            captured.readPixels(argb, startX = 0, startY = 0, width = sampleW, height = sampleH)
                            val blurred = withContext(Dispatchers.Default) {
                                val pass1 = fastBoxBlurArgb(argb, sampleW, sampleH, radius = 5)
                                fastBoxBlurArgb(pass1, sampleW, sampleH, radius = 5)
                            }
                            legacyBlurredBackdrop.blurredBitmap = Bitmap
                                .createBitmap(blurred, sampleW, sampleH, Bitmap.Config.ARGB_8888)
                                .asImageBitmap()
                        }
                    } catch (_: Exception) {
                    }
                    delay(delayMs)
                    delayMs = if (delayMs < 250L) 200L else 450L
                }
            }
        }

        val activeBackdrop: PrismalBackdrop = legacyBlurredBackdrop ?: stageBackdrop

        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (legacyBlurredBackdrop != null) {
                            Modifier.onGloballyPositioned { coords ->
                                if (coords.isAttached) {
                                    legacyBlurredBackdrop.stageCoordinates = coords
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .prismalGlassLayer(stageBackdrop),
                content = backgroundContent
            )
            CompositionLocalProvider(
                LocalPrismalSupported provides true,
                LocalPrismalPipeline provides activePipeline,
                LocalPrismalBackdrop provides activeBackdrop,
                LocalPrismalParentGlassLayer provides null
            ) {
                Box(modifier = Modifier.fillMaxSize(), content = overlayContent)
            }
        }
    }
}

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    fillColor: Color = LiquidColors.glassFill,
    shadowElevation: Dp = 10.dp,
    blurRadius: Dp = 14.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 28.dp
): Modifier {
    val lc = LiquidColors
    val isDark = lc.isDark
    val supported = LocalPrismalSupported.current
    val pipeline = LocalPrismalPipeline.current
    val backdrop: PrismalBackdrop? = LocalPrismalParentGlassLayer.current ?: LocalPrismalBackdrop.current
    val density = LocalDensity.current
    val resolvedShape = remember(shape, density) { resolvePrismalShape(shape, density) }

    if (supported && backdrop != null) {
        val isLiquidTier = pipeline == PrismalGlassPipeline.Liquid
        val effectiveBlur = if (isLiquidTier) (blurRadius * 0.52f).coerceAtLeast(5.dp) else blurRadius
        val effectiveRefractionHeight = if (isLiquidTier) refractionHeight.coerceAtLeast(16.dp) else refractionHeight
        val effectiveRefractionAmount = if (isLiquidTier) refractionAmount.coerceAtLeast(34.dp) else refractionAmount
        val effectiveChromatic = if (isLiquidTier) 0.22f else 0.14f
        val surfaceTint = resolvePrismalSurfaceTint(fillColor, isDark, pipeline)

        val borderBrush = remember(isDark, isLiquidTier) {
            Brush.linearGradient(
                colors = when {
                    isLiquidTier && isDark -> listOf(
                        Color.White.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.16f)
                    )
                    isLiquidTier -> listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.34f)
                    )
                    isDark -> listOf(
                        Color.White.copy(alpha = 0.44f),
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.28f)
                    )
                    else -> listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.72f)
                    )
                }
            )
        }
        val borderWidth = if (isLiquidTier) 0.65.dp else 1.15.dp

        return this
            .drawPrismalGlass(
                backdrop = backdrop,
                shape = { resolvedShape },
                effects = {
                    applyPrismalGlassEffects(
                        density = density,
                        adaptiveLuminance = false,
                        luminance = if (isDark) 0.18f else 0.82f,
                        blurRadiusPx = with(density) { effectiveBlur.toPx() },
                        refractionHeightPx = with(density) { effectiveRefractionHeight.toPx() },
                        refractionAmountPx = with(density) { effectiveRefractionAmount.toPx() },
                        chromaticAberration = effectiveChromatic,
                        useVibrancy = false
                    )
                },
                specular = {
                    if (isLiquidTier || !isDark) PrismalSpecular.Default else PrismalSpecular.Ambient
                },
                depthShadow = if (shadowElevation > 3.dp) {
                    {
                        PrismalDepthShadow(
                            radius = (shadowElevation * 1.6f).coerceAtLeast(6.dp),
                            color = Color.Black.copy(alpha = if (isDark) 0.36f else 0.12f)
                        )
                    }
                } else null,
                depthInset = if (isLiquidTier) {
                    { PrismalDepthInset(radius = 8.dp, alpha = if (isDark) 0.30f else 0.18f) }
                } else null,
                onDrawSurface = {
                    if (surfaceTint.alpha > 0.01f) {
                        drawRect(surfaceTint)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = when {
                                isLiquidTier && isDark -> listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                                isLiquidTier -> listOf(Color.White.copy(alpha = 0.20f), Color.Transparent)
                                isDark -> listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                                else -> listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
                            },
                            endY = size.height * 0.48f
                        )
                    )
                }
            )
            .clip(resolvedShape)
            .border(width = borderWidth, brush = borderBrush, shape = resolvedShape)
    }

    val rimBrush = Brush.linearGradient(colors = listOf(lc.rimTopLeft, lc.rimMid, lc.rimBottomRight))
    val sheenColor = lc.sheenTop
    return this
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = if (isDark) Color(0x66020617) else Color(0x241E40AF),
            spotColor = if (isDark) Color(0x66020617) else Color(0x241E40AF)
        )
        .clip(shape)
        .background(fillColor, shape)
        .drawWithContent {
            drawContent()
            drawLine(
                brush = Brush.horizontalGradient(colors = listOf(Color.Transparent, sheenColor, Color.Transparent)),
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
    val supported = LocalPrismalSupported.current
    val backdrop: PrismalBackdrop? = LocalPrismalParentGlassLayer.current ?: LocalPrismalBackdrop.current
    val pipeline = LocalPrismalPipeline.current
    val isDark = LiquidColors.isDark
    val density = LocalDensity.current
    val resolvedShape = remember(shape, density) { resolvePrismalShape(shape, density) }

    if (onClick != null && supported && backdrop != null) {
        val isLiquidTier = pipeline == PrismalGlassPipeline.Liquid
        val scope = rememberCoroutineScope()
        val pressRipple = remember(scope) { PrismalPressRipple(animationScope = scope) }
        val pressLiftPx = with(density) { 4.dp.toPx() }
        val surfaceTint = resolvePrismalSurfaceTint(fillColor, isDark, pipeline)
        val borderBrush = remember(isDark, isLiquidTier) {
            Brush.linearGradient(
                colors = when {
                    isLiquidTier && isDark -> listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.16f))
                    isLiquidTier -> listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.34f))
                    isDark -> listOf(Color.White.copy(alpha = 0.44f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.28f))
                    else -> listOf(Color.White.copy(alpha = 0.96f), Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.74f))
                }
            )
        }
        val borderWidth = if (isLiquidTier) 0.65.dp else 1.15.dp

        Box(
            modifier = modifier
                .drawPrismalGlass(
                    backdrop = backdrop,
                    shape = { resolvedShape },
                    effects = {
                        applyPrismalGlassEffects(
                            density = density,
                            adaptiveLuminance = false,
                            luminance = if (isDark) 0.18f else 0.82f,
                            blurRadiusPx = with(density) { (if (isLiquidTier) 7.dp else 12.dp).toPx() },
                            refractionHeightPx = with(density) { (if (isLiquidTier) 16.dp else 12.dp).toPx() },
                            refractionAmountPx = with(density) { (if (isLiquidTier) 32.dp else 22.dp).toPx() },
                            chromaticAberration = if (isLiquidTier) 0.22f else 0.12f,
                            useVibrancy = false
                        )
                    },
                    specular = { if (isLiquidTier || !isDark) PrismalSpecular.Default else PrismalSpecular.Ambient },
                    depthShadow = {
                        PrismalDepthShadow(
                            radius = 14.dp,
                            color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f)
                        )
                    },
                    depthInset = if (isLiquidTier) {
                        { PrismalDepthInset(radius = 8.dp, alpha = if (isDark) 0.30f else 0.18f) }
                    } else null,
                    layerBlock = {
                        val width = size.width.coerceAtLeast(1f)
                        val heightPx = size.height.coerceAtLeast(1f)
                        val progress = pressRipple.pressProgress
                        val scale = lerp(1f, 1f + pressLiftPx / heightPx, progress)
                        val maxOffset = size.minDimension.coerceAtLeast(1f)
                        val offset = pressRipple.offset
                        translationX = maxOffset * tanh(0.04f * offset.x / maxOffset)
                        translationY = maxOffset * tanh(0.04f * offset.y / maxOffset)
                        val maxDragScale = pressLiftPx / heightPx
                        val offsetAngle = atan2(offset.y, offset.x)
                        scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (width / heightPx).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (heightPx / width).fastCoerceAtMost(1f)
                    },
                    onDrawSurface = {
                        if (surfaceTint.alpha > 0.01f) drawRect(surfaceTint)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = if (isDark) 0.09f else 0.24f), Color.Transparent),
                                endY = size.height * 0.48f
                            )
                        )
                        if (pressRipple.pressProgress > 0.01f) {
                            drawRect(
                                color = Color.White.copy(alpha = 0.18f * pressRipple.pressProgress),
                                blendMode = BlendMode.Plus
                            )
                        }
                    }
                )
                .clip(resolvedShape)
                .border(borderWidth, borderBrush, resolvedShape)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .then(pressRipple.modifier)
                .then(pressRipple.gestureModifier)
                .padding(contentPadding),
            content = content
        )
        return
    }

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
    GlassPressSurface(
        onClick = onClick,
        shape = CircleShape,
        fillColor = LiquidColors.glassFill,
        shadowElevation = 6.dp,
        blurRadius = 10.dp,
        refractionHeight = 12.dp,
        refractionAmount = 22.dp,
        modifier = modifier.size(size)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassPressSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    fillColor: Color = LiquidColors.glassFill,
    solidAccent: Boolean = false,
    enabled: Boolean = true,
    shadowElevation: Dp = 4.dp,
    blurRadius: Dp = 10.dp,
    refractionHeight: Dp = 12.dp,
    refractionAmount: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val supported = LocalPrismalSupported.current
    val backdrop: PrismalBackdrop? = LocalPrismalParentGlassLayer.current ?: LocalPrismalBackdrop.current
    val pipeline = LocalPrismalPipeline.current
    val isDark = LiquidColors.isDark
    val density = LocalDensity.current
    val resolvedShape = remember(shape, density) { resolvePrismalShape(shape, density) }
    val lc = LiquidColors

    if (supported && backdrop != null && !solidAccent) {
        val isLiquidTier = pipeline == PrismalGlassPipeline.Liquid
        val scope = rememberCoroutineScope()
        val pressRipple = remember(scope, enabled) {
            if (enabled) PrismalPressRipple(animationScope = scope) else null
        }
        val pressLiftPx = with(density) { 4.dp.toPx() }
        val effectiveTint = resolvePrismalSurfaceTint(fillColor, isDark, pipeline)
        val borderBrush = remember(isDark, isLiquidTier) {
            Brush.linearGradient(
                colors = when {
                    isLiquidTier && isDark -> listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.16f))
                    isLiquidTier -> listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.34f))
                    isDark -> listOf(Color.White.copy(alpha = 0.44f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.28f))
                    else -> listOf(Color.White.copy(alpha = 0.96f), Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.74f))
                }
            )
        }
        val borderWidth = if (isLiquidTier) 0.65.dp else 1.15.dp

        Box(
            modifier = modifier
                .drawPrismalGlass(
                    backdrop = backdrop,
                    shape = { resolvedShape },
                    effects = {
                        applyPrismalGlassEffects(
                            density = density,
                            adaptiveLuminance = false,
                            luminance = if (isDark) 0.18f else 0.82f,
                            blurRadiusPx = with(density) { (if (isLiquidTier) blurRadius * 0.55f else blurRadius).coerceAtLeast(5.dp).toPx() },
                            refractionHeightPx = with(density) { refractionHeight.toPx() },
                            refractionAmountPx = with(density) { refractionAmount.toPx() },
                            chromaticAberration = if (isLiquidTier) 0.22f else 0.12f,
                            useVibrancy = false
                        )
                    },
                    specular = { if (isLiquidTier || !isDark) PrismalSpecular.Default else PrismalSpecular.Ambient },
                    depthShadow = if (shadowElevation > 2.dp) {
                        {
                            PrismalDepthShadow(
                                radius = (shadowElevation * 1.5f).coerceAtLeast(4.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.11f)
                            )
                        }
                    } else null,
                    depthInset = if (isLiquidTier) {
                        { PrismalDepthInset(radius = 6.dp, alpha = if (isDark) 0.26f else 0.16f) }
                    } else null,
                    layerBlock = if (pressRipple != null) {
                        {
                            val width = size.width.coerceAtLeast(1f)
                            val heightPx = size.height.coerceAtLeast(1f)
                            val progress = pressRipple.pressProgress
                            val scale = lerp(1f, 1f + pressLiftPx / heightPx, progress)
                            val maxOffset = size.minDimension.coerceAtLeast(1f)
                            val offset = pressRipple.offset
                            translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                            translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                            val maxDragScale = pressLiftPx / heightPx
                            val offsetAngle = atan2(offset.y, offset.x)
                            scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (width / heightPx).fastCoerceAtMost(1f)
                            scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (heightPx / width).fastCoerceAtMost(1f)
                        }
                    } else null,
                    onDrawSurface = {
                        if (effectiveTint.alpha > 0.01f) drawRect(effectiveTint)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = if (isDark) 0.10f else 0.26f), Color.Transparent),
                                endY = size.height * 0.50f
                            )
                        )
                        if (pressRipple != null && pressRipple.pressProgress > 0.01f) {
                            drawRect(
                                color = Color.White.copy(alpha = 0.24f * pressRipple.pressProgress),
                                blendMode = BlendMode.Plus
                            )
                        }
                    }
                )
                .clip(resolvedShape)
                .border(borderWidth, borderBrush, resolvedShape)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .then(
                    if (pressRipple != null) Modifier.then(pressRipple.modifier).then(pressRipple.gestureModifier)
                    else Modifier
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
        return
    }

    val scope = rememberCoroutineScope()
    val pressRipple = remember(scope, enabled) {
        if (enabled) PrismalPressRipple(animationScope = scope) else null
    }
    Box(
        modifier = modifier
            .shadow(shadowElevation, shape, ambientColor = lc.primaryGlow, spotColor = lc.primaryGlow)
            .clip(shape)
            .background(fillColor, shape)
            .drawWithContent {
                drawContent()
                if (pressRipple != null && pressRipple.pressProgress > 0.01f) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.22f * pressRipple.pressProgress),
                        blendMode = BlendMode.Plus
                    )
                }
            }
            .then(
                if (pressRipple != null) Modifier.then(pressRipple.modifier).then(pressRipple.gestureModifier)
                else Modifier
            )
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}
