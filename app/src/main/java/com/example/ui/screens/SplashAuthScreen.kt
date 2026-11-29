package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonEnd
import com.example.ui.theme.DarkInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.components.omniMidnightBackdrop
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverSecondary
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SplashAuthScreen(
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit,
    onContinueOnPhone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .omniMidnightBackdrop(showOrbs = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Minimalist Animated "Omni" Brand Mark + Title + Subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                OmniBrandMark(modifier = Modifier.size(116.dp))

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 40.sp,
                        letterSpacing = (-0.8).sp
                    ),
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp
                    ),
                    color = SilverSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom High-Contrast Native Auth Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!authError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonEnd.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonEnd,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // High-contrast Pure White Flagship Button
                Button(
                    onClick = onGoogleSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = DarkInk,
                        disabledContainerColor = PureWhite.copy(alpha = 0.65f),
                        disabledContentColor = DarkInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("google_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = DarkInk,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Signing in…",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            tint = DarkInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.continue_with_google),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                            color = DarkInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Frosted-Glass High-Contrast Phone Button
                OutlinedButton(
                    onClick = onContinueOnPhone,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, GlassBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GlassSurface,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("phone_signin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.continue_with_phone),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OmniBrandMark(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "omni_mark")
    val orbitAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing)
        ),
        label = "omni_orbit"
    )
    val breathState = infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "omni_breath"
    )

    val glowBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                ElectricCyan.copy(alpha = 0.16f),
                NeonGreen.copy(alpha = 0.08f),
                Color.Transparent
            )
        )
    }
    val ringBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.25f),
                PureWhite,
                ElectricCyan,
                NeonGreen,
                PureWhite.copy(alpha = 0.25f)
            )
        )
    }

    Canvas(modifier = modifier) {
        val orbitAngle = orbitAngleState.value
        val breath = breathState.value
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        drawCircle(
            brush = glowBrush,
            radius = radius,
            center = center
        )

        val outerR = radius * 0.64f * breath
        drawCircle(
            brush = ringBrush,
            radius = outerR,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )

        val arcR = radius * 0.78f
        drawArc(
            color = PureWhite.copy(alpha = 0.35f),
            startAngle = orbitAngle,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = Offset(center.x - arcR, center.y - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )

        val barOffsets = floatArrayOf(-2f, -1f, 0f, 1f, 2f)
        val spacing = radius * 0.14f
        for (idx in barOffsets.indices) {
            val step = barOffsets[idx]
            val phase = (orbitAngle * 0.05f) + idx * 0.9f
            val h = radius * (0.14f + 0.14f * abs(sin(phase))) *
                (if (idx == 2) 1.35f else 1f)
            val x = center.x + step * spacing
            drawLine(
                color = PureWhite,
                start = Offset(x, center.y - h),
                end = Offset(x, center.y + h),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
