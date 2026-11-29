package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.OledBlack
import com.example.ui.theme.PureWhite

@Composable
internal fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.20f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 200f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 135f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 35f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.92f, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun AppleMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val leafPath = Path().apply {
            moveTo(w * 0.51f, h * 0.24f)
            cubicTo(w * 0.52f, h * 0.12f, w * 0.62f, h * 0.04f, w * 0.71f, h * 0.04f)
            cubicTo(w * 0.72f, h * 0.15f, w * 0.61f, h * 0.24f, w * 0.51f, h * 0.24f)
            close()
        }
        drawPath(path = leafPath, color = PureWhite)

        val bodyPath = Path().apply {
            moveTo(w * 0.78f, h * 0.55f)
            cubicTo(w * 0.78f, h * 0.43f, w * 0.87f, h * 0.37f, w * 0.88f, h * 0.36f)
            cubicTo(w * 0.82f, h * 0.28f, w * 0.73f, h * 0.27f, w * 0.69f, h * 0.27f)
            cubicTo(w * 0.62f, h * 0.27f, w * 0.56f, h * 0.31f, w * 0.52f, h * 0.31f)
            cubicTo(w * 0.47f, h * 0.31f, w * 0.41f, h * 0.27f, w * 0.34f, h * 0.27f)
            cubicTo(w * 0.25f, h * 0.27f, w * 0.14f, h * 0.34f, w * 0.12f, h * 0.49f)
            cubicTo(w * 0.10f, h * 0.66f, w * 0.22f, h * 0.92f, w * 0.34f, h * 0.92f)
            cubicTo(w * 0.41f, h * 0.92f, w * 0.45f, h * 0.88f, w * 0.52f, h * 0.88f)
            cubicTo(w * 0.59f, h * 0.88f, w * 0.62f, h * 0.92f, w * 0.69f, h * 0.92f)
            cubicTo(w * 0.80f, h * 0.92f, w * 0.89f, h * 0.74f, w * 0.90f, h * 0.68f)
            cubicTo(w * 0.82f, h * 0.64f, w * 0.78f, h * 0.60f, w * 0.78f, h * 0.55f)
            close()
        }
        drawPath(path = bodyPath, color = PureWhite)
    }
}

@Composable
internal fun OmniCartoonMascotScene(
    digitCount: Int,
    minDigits: Int,
    isFormReady: Boolean = false,
    isSigningIn: Boolean = false,
    compact: Boolean = false
) {
    val isReady = isFormReady || digitCount >= minDigits
    val isTyping = digitCount > 0 && !isReady
    val digitFraction = (digitCount.toFloat() / minDigits.coerceAtLeast(1)).coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "omni_mascot")
    val bobState = infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )
    val idleMicroShakeState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3600
                0f at 0
                -1.2f at 900
                1.2f at 1800
                0f at 2450
                -2.6f at 2620
                2.6f at 2790
                -1.6f at 2940
                1.1f at 3080
                0f at 3260
                0f at 3600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_micro_shake"
    )
    val armWaveState = infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_wave"
    )
    val blinkState = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3600
                1f at 0
                1f at 3120
                0.08f at 3270
                1f at 3420
                1f at 3600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_blink"
    )
    val accentPulseState = infiniteTransition.animateFloat(
        initialValue = 0.56f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_accent_pulse"
    )

    val popScaleState = animateFloatAsState(
        targetValue = if (isReady || isSigningIn) 1.08f else if (isTyping) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 360f),
        label = "mascot_pop"
    )
    val headTiltState = animateFloatAsState(
        targetValue = when {
            isSigningIn -> -5f
            isReady -> 0f
            isTyping -> (digitFraction - 0.5f) * 7f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 280f),
        label = "mascot_tilt"
    )
    val eyeTrackState = animateFloatAsState(
        targetValue = if (isTyping) (digitFraction - 0.5f) * 3.8f else 0f,
        animationSpec = tween(150),
        label = "mascot_eye_track"
    )

    val headShellBrush = remember {
        Brush.radialGradient(colors = listOf(Color(0xFF2E333F), Color(0xFF151922), Color(0xFF07090D)))
    }
    val headRimBrush = remember(isReady, isSigningIn) {
        Brush.verticalGradient(
            colors = listOf(
                when {
                    isReady -> NeonGreen
                    isSigningIn -> ElectricCyan
                    else -> PureWhite.copy(alpha = 0.88f)
                },
                when {
                    isReady -> NeonGreen.copy(alpha = 0.65f)
                    isSigningIn -> ElectricCyan.copy(alpha = 0.55f)
                    else -> NeonGreen.copy(alpha = 0.36f)
                }
            )
        )
    }
    val torsoBrush = remember {
        Brush.radialGradient(colors = listOf(Color(0xFF232732), Color(0xFF10131B), Color(0xFF05070A)))
    }
    val visorHighlightBrush = remember {
        Brush.linearGradient(colors = listOf(PureWhite.copy(alpha = 0.22f), PureWhite.copy(alpha = 0.04f), Color.Transparent))
    }
    val shadowBrush = remember(isReady) {
        Brush.radialGradient(
            colors = listOf(
                if (isReady) NeonGreen.copy(alpha = 0.34f) else NeonGreen.copy(alpha = 0.16f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("omni_cartoon_mascot_card"),
        contentAlignment = Alignment.Center
    ) {
        val outerWidth = if (compact) 128.dp else 156.dp
        val outerHeight = if (compact) 74.dp else 98.dp
        val mascotScale = if (compact) 0.72f else 0.94f

        Box(
            modifier = Modifier.size(width = outerWidth, height = outerHeight),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(width = 68.dp, height = 11.dp)
                    .graphicsLayer {
                        val lift = (bobState.value + 4.5f) / 9f
                        val shadowScale = (0.85f + lift * 0.20f) * mascotScale
                        scaleX = shadowScale
                        scaleY = shadowScale
                        alpha = 0.46f + lift * 0.34f
                    }
                    .background(brush = shadowBrush, shape = CircleShape)
            )

            Box(
                modifier = Modifier
                    .size(width = 144.dp, height = 114.dp)
                    .padding(bottom = 4.dp)
                    .graphicsLayer {
                        translationY = bobState.value.dp.toPx() * mascotScale
                        rotationZ = headTiltState.value + idleMicroShakeState.value
                        val s = popScaleState.value * mascotScale
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 14.dp)
                        .size(24.dp)
                        .graphicsLayer {
                            rotationZ = if (isReady || isSigningIn) armWaveState.value * 1.45f else armWaveState.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pulse = accentPulseState.value
                        val accent = if (isSigningIn) ElectricCyan else NeonGreen.copy(alpha = 0.65f + 0.35f * pulse)
                        drawRoundRect(
                            brush = torsoBrush,
                            topLeft = Offset(size.width * 0.14f, size.height * 0.20f),
                            size = Size(size.width * 0.74f, size.height * 0.58f),
                            cornerRadius = CornerRadius(size.minDimension * 0.36f, size.minDimension * 0.36f)
                        )
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(size.width * 0.14f, size.height * 0.20f),
                            size = Size(size.width * 0.74f, size.height * 0.58f),
                            cornerRadius = CornerRadius(size.minDimension * 0.36f, size.minDimension * 0.36f),
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                }

                Canvas(modifier = Modifier.size(width = 108.dp, height = 110.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val pulse = accentPulseState.value
                    val baseAccent = if (isSigningIn) ElectricCyan else NeonGreen
                    val pulsingAccent = baseAccent.copy(alpha = if (isReady) 1f else 0.68f + 0.32f * pulse)
                    val visorFill = Color(0xFF03060A)

                    val torsoW = w * 0.46f
                    val torsoH = h * 0.22f
                    val torsoTop = h * 0.73f
                    drawRoundRect(
                        brush = torsoBrush,
                        topLeft = Offset(cx - torsoW / 2f, torsoTop),
                        size = Size(torsoW, torsoH),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                    drawRoundRect(
                        color = pulsingAccent.copy(alpha = 0.76f),
                        topLeft = Offset(cx - torsoW / 2f, torsoTop),
                        size = Size(torsoW, torsoH),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val barW = 2.4.dp.toPx()
                    val barMidY = torsoTop + torsoH * 0.54f
                    val eqScale = 0.85f + 0.30f * pulse
                    val sideBase = when {
                        isReady || isSigningIn -> 6.dp.toPx()
                        isTyping -> 5.dp.toPx()
                        else -> 4.2.dp.toPx()
                    }
                    val midBase = when {
                        isReady || isSigningIn -> 10.dp.toPx()
                        isTyping -> 8.5.dp.toPx()
                        else -> 7.2.dp.toPx()
                    }
                    for (idx in 0..2) {
                        val bh = (if (idx == 1) midBase else sideBase) * eqScale
                        val bx = cx + (idx - 1) * 5.dp.toPx()
                        drawLine(
                            color = pulsingAccent,
                            start = Offset(bx, barMidY - bh / 2f),
                            end = Offset(bx, barMidY + bh / 2f),
                            strokeWidth = barW,
                            cap = StrokeCap.Round
                        )
                    }

                    drawRoundRect(
                        brush = torsoBrush,
                        topLeft = Offset(w * 0.14f, h * 0.76f),
                        size = Size(13.dp.toPx(), 9.5.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                    drawRoundRect(
                        color = pulsingAccent.copy(alpha = 0.82f),
                        topLeft = Offset(w * 0.14f, h * 0.76f),
                        size = Size(13.dp.toPx(), 9.5.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val antBaseY = h * 0.18f
                    val antTopY = h * 0.06f
                    drawLine(
                        color = PureWhite.copy(alpha = 0.92f),
                        start = Offset(cx, antBaseY),
                        end = Offset(cx, antTopY),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = baseAccent.copy(alpha = 0.16f + 0.28f * pulse),
                        radius = (6.8f + 1.8f * pulse).dp.toPx(),
                        center = Offset(cx, antTopY)
                    )
                    drawCircle(
                        color = pulsingAccent,
                        radius = 5.0.dp.toPx(),
                        center = Offset(cx, antTopY)
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = 1.8.dp.toPx(),
                        center = Offset(cx - 1.3.dp.toPx(), antTopY - 1.3.dp.toPx())
                    )

                    val podW = w * 0.115f
                    val podH = h * 0.27f
                    val podTop = h * 0.35f
                    drawRoundRect(
                        color = pulsingAccent,
                        topLeft = Offset(w * 0.03f, podTop),
                        size = Size(podW, podH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawLine(
                        color = PureWhite.copy(alpha = 0.65f),
                        start = Offset(w * 0.07f, podTop + 4.dp.toPx()),
                        end = Offset(w * 0.07f, podTop + podH - 4.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawRoundRect(
                        color = pulsingAccent,
                        topLeft = Offset(w * 0.855f, podTop),
                        size = Size(podW, podH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawLine(
                        color = PureWhite.copy(alpha = 0.65f),
                        start = Offset(w * 0.895f, podTop + 4.dp.toPx()),
                        end = Offset(w * 0.895f, podTop + podH - 4.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val headLeft = w * 0.12f
                    val headTop = h * 0.18f
                    val headW = w * 0.76f
                    val headH = h * 0.58f
                    val headRadius = CornerRadius(27.dp.toPx(), 27.dp.toPx())
                    drawRoundRect(
                        brush = headShellBrush,
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = headRadius
                    )
                    drawArc(
                        color = PureWhite.copy(alpha = 0.24f),
                        startAngle = 205f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(headLeft + 6.dp.toPx(), headTop + 3.dp.toPx()),
                        size = Size(headW - 12.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        brush = headRimBrush,
                        topLeft = Offset(headLeft, headTop),
                        size = Size(headW, headH),
                        cornerRadius = headRadius,
                        style = Stroke(width = 2.2.dp.toPx())
                    )

                    val visorLeft = w * 0.19f
                    val visorTop = h * 0.26f
                    val visorW = w * 0.62f
                    val visorH = h * 0.42f
                    val visorRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx())
                    drawRoundRect(
                        color = visorFill,
                        topLeft = Offset(visorLeft, visorTop),
                        size = Size(visorW, visorH),
                        cornerRadius = visorRadius
                    )
                    drawRoundRect(
                        brush = visorHighlightBrush,
                        topLeft = Offset(visorLeft + 2.dp.toPx(), visorTop + 2.dp.toPx()),
                        size = Size(visorW - 4.dp.toPx(), visorH * 0.46f),
                        cornerRadius = CornerRadius(17.dp.toPx(), 17.dp.toPx())
                    )
                    drawRoundRect(
                        color = pulsingAccent.copy(alpha = 0.68f),
                        topLeft = Offset(visorLeft, visorTop),
                        size = Size(visorW, visorH),
                        cornerRadius = visorRadius,
                        style = Stroke(width = 1.4.dp.toPx())
                    )

                    val eyeTrackPx = eyeTrackState.value.dp.toPx()
                    val eyeY = h * 0.44f
                    val leftEyeX = w * 0.38f + eyeTrackPx
                    val rightEyeX = w * 0.62f + eyeTrackPx

                    if (isReady) {
                        val happyStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        val eyeArcW = 11.dp.toPx()
                        val eyeArcH = 8.dp.toPx()
                        drawArc(
                            color = NeonGreen,
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(leftEyeX - eyeArcW / 2f, eyeY - eyeArcH / 2f),
                            size = Size(eyeArcW, eyeArcH),
                            style = happyStroke
                        )
                        drawArc(
                            color = NeonGreen,
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(rightEyeX - eyeArcW / 2f, eyeY - eyeArcH / 2f),
                            size = Size(eyeArcW, eyeArcH),
                            style = happyStroke
                        )
                        drawCircle(color = NeonGreen, radius = 2.dp.toPx(), center = Offset(w * 0.14f, h * 0.25f))
                        drawCircle(color = ElectricCyan, radius = 2.2.dp.toPx(), center = Offset(w * 0.87f, h * 0.23f))
                    } else {
                        if (isTyping) {
                            drawLine(
                                color = NeonGreen.copy(alpha = 0.85f),
                                start = Offset(leftEyeX - 5.dp.toPx(), eyeY - 9.5.dp.toPx()),
                                end = Offset(leftEyeX + 4.dp.toPx(), eyeY - 11.dp.toPx()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = NeonGreen.copy(alpha = 0.85f),
                                start = Offset(rightEyeX - 4.dp.toPx(), eyeY - 11.dp.toPx()),
                                end = Offset(rightEyeX + 5.dp.toPx(), eyeY - 9.5.dp.toPx()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        val blinkScale = blinkState.value
                        val eyeW = 10.dp.toPx()
                        val eyeH = (12.dp.toPx() * blinkScale).coerceAtLeast(2.dp.toPx())
                        val eyeCorner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        val eyeColor = when {
                            isSigningIn -> ElectricCyan
                            isTyping -> NeonGreen
                            else -> PureWhite
                        }
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(leftEyeX - eyeW / 2f, eyeY - eyeH / 2f),
                            size = Size(eyeW, eyeH),
                            cornerRadius = eyeCorner
                        )
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(rightEyeX - eyeW / 2f, eyeY - eyeH / 2f),
                            size = Size(eyeW, eyeH),
                            cornerRadius = eyeCorner
                        )
                        if (blinkScale > 0.5f) {
                            val catchR = 2.dp.toPx()
                            drawCircle(
                                color = OledBlack,
                                radius = catchR,
                                center = Offset(leftEyeX + 1.5.dp.toPx(), eyeY - 1.8.dp.toPx())
                            )
                            drawCircle(
                                color = OledBlack,
                                radius = catchR,
                                center = Offset(rightEyeX + 1.5.dp.toPx(), eyeY - 1.8.dp.toPx())
                            )
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.9f),
                                radius = 0.9.dp.toPx(),
                                center = Offset(leftEyeX - 1.7.dp.toPx(), eyeY + 2.dp.toPx())
                            )
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.9f),
                                radius = 0.9.dp.toPx(),
                                center = Offset(rightEyeX - 1.7.dp.toPx(), eyeY + 2.dp.toPx())
                            )
                        }
                    }

                    val cheekAlpha = if (isReady) 0.56f else 0.28f
                    drawCircle(
                        color = pulsingAccent.copy(alpha = cheekAlpha),
                        radius = 3.4.dp.toPx(),
                        center = Offset(w * 0.27f, h * 0.53f)
                    )
                    drawCircle(
                        color = pulsingAccent.copy(alpha = cheekAlpha),
                        radius = 3.4.dp.toPx(),
                        center = Offset(w * 0.73f, h * 0.53f)
                    )

                    val smileW = if (isReady) 18.dp.toPx() else 13.dp.toPx()
                    val smileH = if (isReady) 10.5.dp.toPx() else 6.8.dp.toPx()
                    val smileY = h * 0.55f
                    drawArc(
                        color = pulsingAccent,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - smileW / 2f, smileY - smileH / 2f),
                        size = Size(smileW, smileH),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
