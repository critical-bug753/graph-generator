package com.yourcollege.graphgenerator

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.styropyr0.prismal.PrismalBackdrop
import com.styropyr0.prismal.PrismalGlass
import com.styropyr0.prismal.PrismalGlassPipeline
import com.styropyr0.prismal.components.LocalPrismalBottomTabHighlightedIndex
import com.styropyr0.prismal.components.LocalPrismalParentGlassLayer
import com.styropyr0.prismal.components.PrismalGlassBottomTab
import com.styropyr0.prismal.components.PrismalGlassBottomTabs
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
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

// ------------------------------------------------------------------
// PrismalAGSL Liquid Glass runtime locals (imported from solar-shadow-navigator)
// ------------------------------------------------------------------

val LocalPrismalBackdrop = compositionLocalOf<PrismalBackdrop?> { null }
val LocalPrismalSupported = staticCompositionLocalOf { false }
val LocalPrismalPipeline = staticCompositionLocalOf { PrismalGlass.pipeline }

private fun resolvePrismalShape(shape: Shape, density: Density): Shape {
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

private fun resolvePrismalSurfaceTint(
    baseColor: Color,
    isDark: Boolean,
    pipeline: PrismalGlassPipeline
): Color {
    if (baseColor.alpha <= 0.02f) return Color.Transparent
    // Preserve intentionally subtle accent pills/badges so colored text & icons stay crisp.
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

/**
 * Downsampled real-time Gaussian frost backdrop for Android 7–11 (`Legacy` tier, API < 31)
 * where OS `RenderEffect.createBlurEffect` isn't available. Imported from `solar-shadow-navigator`.
 */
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

/**
 * Records [backgroundContent] (our live animated `MathGraphBackground`) into a real
 * [PrismalGlassLayer] so every glass card, keypad key, pill, chip, and floating nav dock
 * inside [overlayContent] refracts real background pixels with AGSL optical dispersion!
 *
 * Automatically degrades across:
 * - Android 13+ (API 33+): **Liquid AGSL** shader refraction + chromatic aberration + specular bevels
 * - Android 12 (API 31–32): **Standard RenderEffect** blur + specular rim
 * - Android 7–11 (API 24–30): **Legacy** downsampled Gaussian frosted backdrop
 */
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

/**
 * Optical Liquid Glass surface modifier powered by `styropyr0/PrismalAGSL` (`drawPrismalGlass`).
 * Falls back cleanly to layered frosted sheen + diagonal specular rim when hardware acceleration
 * or a live backdrop isn't available.
 */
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

    // Fallback (preview / software-rendered)
    val rimBrush = Brush.linearGradient(
        colors = listOf(lc.rimTopLeft, lc.rimMid, lc.rimBottomRight)
    )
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

/**
 * Interactive Liquid Glass card with optional PrismalPressRipple optical spring & lens glow.
 */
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

/**
 * Interactive Liquid Glass button/key surface with real `PrismalPressRipple` spring lift,
 * lens stretch, and additive white press glow on every tap.
 */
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

    // Solid accent button (e.g. "=", active level node) with press glow & spring stretch
    val scope = rememberCoroutineScope()
    val pressRipple = remember(scope, enabled) {
        if (enabled) PrismalPressRipple(animationScope = scope) else null
    }
    val pressLiftPx = with(density) { 4.dp.toPx() }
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
                if (pressRipple != null) {
                    Modifier
                        .then(pressRipple.modifier)
                        .then(pressRipple.gestureModifier)
                } else Modifier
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

/**
 * In-window Liquid Glass modal popup overlay (uses the Activity window's `PrismalGlassLayer`
 * so the real chart, glowing curves, and UI visibly refract through the popup surface!).
 */
@Composable
fun GlassDialogOverlay(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val scrimColor = if (lc.isDark) Color(0x88020617) else Color(0x440F172A)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = scaleIn(tween(200), initialScale = 0.93f) + fadeIn(tween(180)),
                        exit = scaleOut(tween(140), targetScale = 0.95f) + fadeOut(tween(120))
                    )
                    .liquidGlass(
                        shape = RoundedCornerShape(28.dp),
                        fillColor = if (lc.isDark) Color(0x990D1326) else Color(0xCCF8FAFF),
                        shadowElevation = 20.dp,
                        blurRadius = 22.dp,
                        refractionHeight = 20.dp,
                        refractionAmount = 38.dp
                    )
                    // Consume taps inside the card so they don't dismiss the overlay
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface
                    )
                    content()
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/**
 * Unified Liquid Glass input field used across all popups (Edit Point, Add Point,
 * Configure Plot, Saved Datasets, Edit Scanned Point).
 */
@Composable
fun GlassInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    monospace: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    placeholder: String = ""
) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (lc.isDark) Color(0x22FFFFFF) else Color(0xBFFFFFFF),
                    shape = RoundedCornerShape(14.dp)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(lc.rimTopLeft.copy(alpha = 0.55f), lc.rimMid, lc.rimBottomRight.copy(alpha = 0.45f))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = (if (monospace) GrapherMono.Medium else MaterialTheme.typography.bodyMedium).copy(
                        color = cs.onSurfaceVariant.copy(alpha = 0.55f),
                        textAlign = textAlign
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = (if (monospace) GrapherMono.Medium else MaterialTheme.typography.bodyMedium).copy(
                    color = cs.onSurface,
                    textAlign = textAlign
                ),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Detached floating Liquid Glass bottom navigation dock hovering 12dp above bottom edge,
 * refracting the live graph-paper curves behind it via PrismalAGSL.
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
    val isDark = lc.isDark
    val supported = LocalPrismalSupported.current
    val backdrop = LocalPrismalBackdrop.current
    val selectedColor = if (isDark) cs.primary else cs.primary
    val unselectedColor = cs.onSurfaceVariant

    var lastValidTabIndex by remember { mutableIntStateOf(0) }
    val matchingTabIndex = items.indexOfFirst { it.route == currentRoute }
    if (matchingTabIndex >= 0) {
        lastValidTabIndex = matchingTabIndex
    }
    val latestSelectedIndex by rememberUpdatedState(lastValidTabIndex)
    val stableSelectedTabIndex = remember { { latestSelectedIndex } }
    val latestCurrentRoute by rememberUpdatedState(currentRoute)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (supported && backdrop != null) {
            val baseConfig = LocalConfiguration.current
            val themedConfig = remember(baseConfig, isDark) {
                Configuration(baseConfig).apply {
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                        if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                }
            }
            CompositionLocalProvider(LocalConfiguration provides themedConfig) {
                PrismalGlassBottomTabs(
                    selectedTabIndex = stableSelectedTabIndex,
                    onTabSelected = { idx ->
                        val target = items.getOrNull(idx) ?: return@PrismalGlassBottomTabs
                        if (target.route != latestCurrentRoute) {
                            onSelect(target.route)
                        }
                    },
                    backdrop = backdrop,
                    tabsCount = items.size,
                    modifier = Modifier.fillMaxWidth(),
                    adaptiveLuminance = false,
                    luminance = { if (isDark) 0.18f else 0.82f },
                    tintDropletContent = true,
                    dropletContentTint = selectedColor,
                    blurRadius = 4.dp,
                    refractionHeight = 12.dp,
                    refractionAmount = 22.dp,
                    dropletChromaticAberration = 0.25f,
                    dropletRefractionHeight = 10.dp,
                    dropletRefractionAmount = 14.dp,
                    dropletContentScaleX = 0.90f,
                    dropletContentScaleY = 0.90f,
                    renderWithLowOverhead = true
                ) {
                    val highlightedIndex = LocalPrismalBottomTabHighlightedIndex.current
                    items.forEachIndexed { index, item ->
                        val isHighlighted = highlightedIndex() == index
                        PrismalGlassBottomTab(
                            onClick = {
                                if (item.route != latestCurrentRoute) {
                                    onSelect(item.route)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isHighlighted) selectedColor else unselectedColor,
                                modifier = Modifier.size(if (isHighlighted) 20.dp else 22.dp)
                            )
                            AnimatedVisibility(visible = isHighlighted) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = selectedColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(999.dp), fillColor = lc.dockFill, shadowElevation = 16.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val tint = if (selected) selectedColor else unselectedColor
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) lc.activeNavFill else Color.Transparent, CircleShape)
                            .clickable { onSelect(item.route) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(if (selected) 19.dp else 21.dp))
                        if (selected) {
                            Text(item.label, fontSize = 10.sp, color = tint, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Living Cartesian Engineering Graph Paper + Animated Curve Particles
// (Recorded inside PrismalGlassLayer so Liquid Glass refracts the live curves!)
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
    // Calm sweeping trail that spawns once every ~2 seconds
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

@Composable
fun MathGraphBackground(modifier: Modifier = Modifier) {
    val lc = LiquidColors
    val cs = MaterialTheme.colorScheme
    // Max 1–2 live particles at any time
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

            // Pure Cartesian graph paper (minor + major grid) — no tinted blue/teal aura orbs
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
