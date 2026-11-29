package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OmniThemeColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class Omni3DIntroBeat {
    GREETING,
    TRANSLATING,
    SCREENING
}

/**
 * Original 3D animated companion stage for Omni AI Assistant.
 * - Sits directly on a pure deep black surface with targeted subtle spotlight lighting
 *   confined strictly to the 3D character and its perspective orbital ring.
 * - Sculpted obsidian-titanium sphere/capsule head, curved glossy glass visor,
 *   3D depth-sorted tilted orbit ring, articulated floating acoustic pods, and chest voice core.
 */
@Composable
fun Omni3DCharacterStage(
    beat: Omni3DIntroBeat,
    isSpeakingAudio: Boolean,
    compact: Boolean,
    onTapCharacter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tapBounce = remember { Animatable(0f) }

    val targetFocalAccent = when (beat) {
        Omni3DIntroBeat.GREETING -> OmniThemeColors.primaryAccent
        Omni3DIntroBeat.TRANSLATING -> Color(0xFF60A5FA)
        Omni3DIntroBeat.SCREENING -> Color(0xFF5EEAD4)
    }
    val focalAccent by animateColorAsState(
        targetValue = targetFocalAccent,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "omni_3d_focal_accent"
    )

    val beatRotationY by animateFloatAsState(
        targetValue = when (beat) {
            Omni3DIntroBeat.GREETING -> -5f
            Omni3DIntroBeat.TRANSLATING -> 7f
            Omni3DIntroBeat.SCREENING -> 0f
        },
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 220f),
        label = "omni_3d_beat_rot_y"
    )
    val beatRotationX by animateFloatAsState(
        targetValue = when (beat) {
            Omni3DIntroBeat.GREETING -> 4f
            Omni3DIntroBeat.TRANSLATING -> -3f
            Omni3DIntroBeat.SCREENING -> 2f
        },
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 220f),
        label = "omni_3d_beat_rot_x"
    )

    LaunchedEffect(beat) {
        tapBounce.snapTo(0f)
        tapBounce.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = 340f)
        )
        tapBounce.animateTo(0f, animationSpec = tween(220))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "omni_3d_character_idle")
    val floatYState = infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "omni_3d_float_y"
    )
    val orbitPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "omni_3d_orbit_phase"
    )
    val swayYState = infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "omni_3d_sway_y"
    )
    val blinkState = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3800
                1f at 0
                1f at 3280
                0.08f at 3440
                1f at 3600
                1f at 3800
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "omni_3d_blink"
    )
    val pulseState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeakingAudio) 640 else 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "omni_3d_pulse"
    )

    val stageHeight = if (compact) 132.dp else 198.dp
    val characterSize = if (compact) 122.dp else 178.dp
    val spotlightWidth = if (compact) 190.dp else 256.dp

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .semantics {
                contentDescription = "Omni AI Voice Assistant 3D animated companion"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                scope.launch {
                    tapBounce.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 420f))
                    tapBounce.animateTo(0f, tween(220))
                }
                onTapCharacter()
            }
            .testTag("omni_3d_character_stage"),
        contentAlignment = Alignment.Center
    ) {
        // Targeted subtle spotlight behind the 3D character only (zero full-screen glow)
        Canvas(
            modifier = Modifier
                .size(width = spotlightWidth, height = stageHeight)
        ) {
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val pulse = pulseState.value
            val glowAlpha = if (isSpeakingAudio) 0.24f + 0.08f * pulse else 0.14f + 0.05f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        focalAccent.copy(alpha = glowAlpha),
                        Color(0x18FFFFFF),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = center
            )

            // Ground elliptical reflection/contact shadow
            val liftFactor = (floatYState.value + 5f) / 10f
            val shadowW = size.width * (0.36f + 0.06f * (1f - liftFactor))
            val shadowH = size.height * 0.08f
            val shadowLeft = (size.width - shadowW) * 0.5f
            val shadowTop = size.height * 0.87f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        focalAccent.copy(alpha = 0.22f * (1f - 0.35f * liftFactor)),
                        Color(0x38000000),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, shadowTop + shadowH * 0.5f),
                    radius = shadowW * 0.62f
                ),
                topLeft = Offset(shadowLeft, shadowTop),
                size = Size(shadowW, shadowH)
            )
        }

        // 3D Perspective Character Canvas
        Canvas(
            modifier = Modifier
                .size(characterSize)
                .graphicsLayer {
                    cameraDistance = 14f * density.density
                    translationY = floatYState.value.dp.toPx() - tapBounce.value * 7.dp.toPx()
                    rotationY = beatRotationY + swayYState.value
                    rotationX = beatRotationX
                    val s = 1f + tapBounce.value * 0.06f
                    scaleX = s
                    scaleY = s
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val headCenterY = h * 0.43f
            val orbitPhase = orbitPhaseState.value
            val pulse = pulseState.value
            val speakBoost = if (isSpeakingAudio) 1.35f else 1f

            // 1. Back half of the tilted 3D perspective orbital ring (drawn BEHIND head)
            drawPerspectiveOrbitHalf(
                center = Offset(cx, headCenterY + h * 0.02f),
                rx = w * 0.46f,
                ry = h * 0.145f,
                tiltDegrees = -15f,
                startAngleDeg = 180f,
                sweepAngleDeg = 180f,
                strokeColor = Color(0x42FFFFFF),
                strokeWidthPx = 1.6.dp.toPx()
            )

            // 2. Sculpted obsidian-titanium floating torso & chest core
            val torsoW = w * 0.36f
            val torsoH = h * 0.20f
            val torsoTop = h * 0.695f
            val torsoLeft = cx - torsoW * 0.5f
            val torsoBrush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF282D38),
                    Color(0xFF141720),
                    Color(0xFF07090D)
                ),
                center = Offset(cx - torsoW * 0.16f, torsoTop + torsoH * 0.28f),
                radius = torsoW * 0.85f
            )
            drawRoundRect(
                brush = torsoBrush,
                topLeft = Offset(torsoLeft, torsoTop),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(torsoH * 0.48f, torsoH * 0.48f)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x55FFFFFF),
                        focalAccent.copy(alpha = 0.55f),
                        Color(0x18FFFFFF)
                    ),
                    start = Offset(torsoLeft, torsoTop),
                    end = Offset(torsoLeft + torsoW, torsoTop + torsoH)
                ),
                topLeft = Offset(torsoLeft, torsoTop),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(torsoH * 0.48f, torsoH * 0.48f),
                style = Stroke(width = 1.3.dp.toPx())
            )

            // Chest Equalizer Voice Core (3 dynamic bars)
            val coreMidY = torsoTop + torsoH * 0.52f
            val eqBarW = 2.6.dp.toPx()
            val eqGap = 5.5.dp.toPx()
            for (i in -1..1) {
                val baseH = if (i == 0) torsoH * 0.50f else torsoH * 0.32f
                val animatedH = baseH * (0.65f + 0.45f * abs(sin(orbitPhase * 1.4f * speakBoost + i * 0.9f)))
                drawLine(
                    color = focalAccent,
                    start = Offset(cx + i * eqGap, coreMidY - animatedH * 0.5f),
                    end = Offset(cx + i * eqGap, coreMidY + animatedH * 0.5f),
                    strokeWidth = eqBarW,
                    cap = StrokeCap.Round
                )
            }

            // 3. Articulated Floating Acoustic Ear Pods (left & right; right pod waves during GREETING)
            val podW = w * 0.085f
            val podH = h * 0.20f
            val podTop = headCenterY - podH * 0.48f
            val waveOffset = if (beat == Omni3DIntroBeat.GREETING) sin(orbitPhase * 1.5f) * 3.5.dp.toPx() else 0f

            drawAcousticPod(
                topLeft = Offset(w * 0.075f, podTop),
                size = Size(podW, podH),
                accent = focalAccent
            )
            drawAcousticPod(
                topLeft = Offset(w - w * 0.075f - podW, podTop - waveOffset),
                size = Size(podW, podH),
                accent = focalAccent
            )

            // 4. Sculpted 3D Obsidian-Titanium Head Shell (offset specular highlight for spherical depth)
            val headW = w * 0.64f
            val headH = h * 0.48f
            val headLeft = cx - headW * 0.5f
            val headTop = headCenterY - headH * 0.5f
            val headCorner = CornerRadius(headW * 0.42f, headH * 0.46f)

            val shellBrush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF343A47),
                    Color(0xFF1A1E28),
                    Color(0xFF0A0C12),
                    Color(0xFF050609)
                ),
                center = Offset(cx - headW * 0.18f, headTop + headH * 0.24f),
                radius = headW * 0.88f
            )
            drawRoundRect(
                brush = shellBrush,
                topLeft = Offset(headLeft, headTop),
                size = Size(headW, headH),
                cornerRadius = headCorner
            )

            // Top specular titanium crest reflection
            drawArc(
                color = Color(0x4DFFFFFF),
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(headLeft + headW * 0.12f, headTop + 3.dp.toPx()),
                size = Size(headW * 0.76f, headH * 0.22f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Fresnel rim stroke (crisp silver upper-left fading into targeted focal accent)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xA6FFFFFF),
                        focalAccent.copy(alpha = 0.75f),
                        Color(0x28FFFFFF)
                    ),
                    start = Offset(headLeft, headTop),
                    end = Offset(headLeft + headW, headTop + headH)
                ),
                topLeft = Offset(headLeft, headTop),
                size = Size(headW, headH),
                cornerRadius = headCorner,
                style = Stroke(width = 1.9.dp.toPx())
            )

            // 5. Recessed Obsidian Glass Visor + Glossy Diagonal Reflection
            val visorW = headW * 0.80f
            val visorH = headH * 0.68f
            val visorLeft = cx - visorW * 0.5f
            val visorTop = headCenterY - visorH * 0.46f
            val visorCorner = CornerRadius(visorW * 0.34f, visorH * 0.40f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF04060A),
                        Color(0xFF010204)
                    )
                ),
                topLeft = Offset(visorLeft, visorTop),
                size = Size(visorW, visorH),
                cornerRadius = visorCorner
            )
            // Subtle glass sheen across upper visor
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x2EFFFFFF),
                        Color(0x0AFFFFFF),
                        Color.Transparent
                    ),
                    start = Offset(visorLeft, visorTop),
                    end = Offset(visorLeft + visorW * 0.65f, visorTop + visorH * 0.55f)
                ),
                topLeft = Offset(visorLeft + 2.dp.toPx(), visorTop + 2.dp.toPx()),
                size = Size(visorW - 4.dp.toPx(), visorH * 0.46f),
                cornerRadius = CornerRadius(visorW * 0.30f, visorH * 0.34f)
            )
            drawRoundRect(
                color = focalAccent.copy(alpha = 0.42f + 0.18f * pulse),
                topLeft = Offset(visorLeft, visorTop),
                size = Size(visorW, visorH),
                cornerRadius = visorCorner,
                style = Stroke(width = 1.1.dp.toPx())
            )

            // 6. Expressive Beat-Specific Animated Eyes & Visor Readout
            val eyeY = visorTop + visorH * 0.45f
            val leftEyeX = cx - visorW * 0.21f
            val rightEyeX = cx + visorW * 0.21f
            val blinkScale = blinkState.value

            when (beat) {
                Omni3DIntroBeat.GREETING -> {
                    // Warm friendly crisp white luminous eyes with subtle catchlight
                    val eyeW = visorW * 0.13f
                    val eyeH = (visorH * 0.25f * blinkScale).coerceAtLeast(2.2.dp.toPx())
                    val r = CornerRadius(eyeW * 0.5f, eyeW * 0.5f)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(leftEyeX - eyeW * 0.5f, eyeY - eyeH * 0.5f),
                        size = Size(eyeW, eyeH),
                        cornerRadius = r
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(rightEyeX - eyeW * 0.5f, eyeY - eyeH * 0.5f),
                        size = Size(eyeW, eyeH),
                        cornerRadius = r
                    )
                    if (blinkScale > 0.5f) {
                        drawCircle(
                            color = focalAccent,
                            radius = 1.6.dp.toPx(),
                            center = Offset(leftEyeX + 1.5.dp.toPx(), eyeY - 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = focalAccent,
                            radius = 1.6.dp.toPx(),
                            center = Offset(rightEyeX + 1.5.dp.toPx(), eyeY - 1.5.dp.toPx())
                        )
                    }
                    // Gentle smile arc
                    val smileW = visorW * 0.24f
                    val smileH = visorH * 0.15f
                    drawArc(
                        color = focalAccent,
                        startAngle = 18f,
                        sweepAngle = 144f,
                        useCenter = false,
                        topLeft = Offset(cx - smileW * 0.5f, visorTop + visorH * 0.62f),
                        size = Size(smileW, smileH),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Omni3DIntroBeat.TRANSLATING -> {
                    // Focused luminous eyes + live bilingual wave bars along lower visor
                    val eyeW = visorW * 0.125f
                    val eyeH = (visorH * 0.21f * blinkScale).coerceAtLeast(2.2.dp.toPx())
                    val r = CornerRadius(eyeW * 0.5f, eyeW * 0.5f)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(leftEyeX - eyeW * 0.5f, eyeY - eyeH * 0.5f),
                        size = Size(eyeW, eyeH),
                        cornerRadius = r
                    )
                    drawRoundRect(
                        color = focalAccent,
                        topLeft = Offset(rightEyeX - eyeW * 0.5f, eyeY - eyeH * 0.5f),
                        size = Size(eyeW, eyeH),
                        cornerRadius = r
                    )
                    val waveCount = 7
                    val waveGap = 4.dp.toPx()
                    val barW = 2.dp.toPx()
                    val startX = cx - ((waveCount - 1) * waveGap) * 0.5f
                    val waveMidY = visorTop + visorH * 0.74f
                    for (idx in 0 until waveCount) {
                        val amp = (0.35f + 0.65f * abs(sin(orbitPhase * 2f + idx * 0.75f))) * visorH * 0.15f
                        drawLine(
                            color = if (idx % 2 == 0) Color.White else focalAccent,
                            start = Offset(startX + idx * waveGap, waveMidY - amp * 0.5f),
                            end = Offset(startX + idx * waveGap, waveMidY + amp * 0.5f),
                            strokeWidth = barW,
                            cap = StrokeCap.Round
                        )
                    }
                }

                Omni3DIntroBeat.SCREENING -> {
                    // Confident happy guardian arcs + crisp shield check pulse
                    val arcW = visorW * 0.16f
                    val arcH = visorH * 0.16f
                    val eyeStroke = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = Color.White,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(leftEyeX - arcW * 0.5f, eyeY - arcH * 0.5f),
                        size = Size(arcW, arcH),
                        style = eyeStroke
                    )
                    drawArc(
                        color = focalAccent,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(rightEyeX - arcW * 0.5f, eyeY - arcH * 0.5f),
                        size = Size(arcW, arcH),
                        style = eyeStroke
                    )
                    // Minimal shield chevron under eyes
                    val shieldPath = Path().apply {
                        moveTo(cx - 8.dp.toPx(), visorTop + visorH * 0.70f)
                        lineTo(cx, visorTop + visorH * 0.79f)
                        lineTo(cx + 8.dp.toPx(), visorTop + visorH * 0.70f)
                    }
                    drawPath(
                        path = shieldPath,
                        color = focalAccent,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 7. Front half of the tilted 3D perspective orbital ring + orbiting luminous node (drawn IN FRONT of head)
            val ringCenter = Offset(cx, headCenterY + h * 0.02f)
            val rx = w * 0.46f
            val ry = h * 0.145f
            drawPerspectiveOrbitHalf(
                center = ringCenter,
                rx = rx,
                ry = ry,
                tiltDegrees = -15f,
                startAngleDeg = 0f,
                sweepAngleDeg = 180f,
                strokeColor = focalAccent.copy(alpha = 0.75f),
                strokeWidthPx = 1.9.dp.toPx()
            )

            // Orbiting light node (only emphasized brightly when crossing front hemisphere)
            val tiltRad = (-15f * PI / 180f).toFloat()
            val localX = rx * cos(orbitPhase)
            val localY = ry * sin(orbitPhase)
            val rotX = localX * cos(tiltRad) - localY * sin(tiltRad)
            val rotY = localX * sin(tiltRad) + localY * cos(tiltRad)
            val nodePos = Offset(ringCenter.x + rotX, ringCenter.y + rotY)
            val isFrontHemisphere = sin(orbitPhase) >= 0f
            val nodeAlpha = if (isFrontHemisphere) 1f else 0.35f
            val nodeScale = if (isFrontHemisphere) 1.15f else 0.78f

            drawCircle(
                color = focalAccent.copy(alpha = 0.28f * nodeAlpha),
                radius = 7.5.dp.toPx() * nodeScale,
                center = nodePos
            )
            drawCircle(
                color = Color.White.copy(alpha = nodeAlpha),
                radius = 3.2.dp.toPx() * nodeScale,
                center = nodePos
            )
        }
    }
}

private fun DrawScope.drawPerspectiveOrbitHalf(
    center: Offset,
    rx: Float,
    ry: Float,
    tiltDegrees: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    strokeColor: Color,
    strokeWidthPx: Float
) {
    rotate(degrees = tiltDegrees, pivot = center) {
        drawArc(
            color = strokeColor,
            startAngle = startAngleDeg,
            sweepAngle = sweepAngleDeg,
            useCenter = false,
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawAcousticPod(
    topLeft: Offset,
    size: Size,
    accent: Color
) {
    val radius = CornerRadius(size.width * 0.5f, size.width * 0.5f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2B303B), Color(0xFF10131A))
        ),
        topLeft = topLeft,
        size = size,
        cornerRadius = radius
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.80f),
        topLeft = topLeft,
        size = size,
        cornerRadius = radius,
        style = Stroke(width = 1.2.dp.toPx())
    )
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.25f),
        end = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.75f),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}
