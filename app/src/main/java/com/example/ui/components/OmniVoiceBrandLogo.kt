package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.BrandConfig
import com.example.ui.theme.CoolGraySecondary
import com.example.ui.theme.CyberMint
import com.example.ui.theme.DarkSlateSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhitePrimary
import com.example.ui.theme.OmniThemeColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateBorder
import kotlin.math.abs
import kotlin.math.sin

/**
 * Modular brand emblem for Omni AI Assistant.
 * Pass a custom [customPainter] to swap in an external logo asset without modifying layout callers.
 */
@Composable
fun OmniVoiceBrandLogo(
    modifier: Modifier = Modifier,
    customPainter: Painter? = null,
    contentDescription: String? = BrandConfig.APP_NAME,
    animated: Boolean = true
) {
    if (customPainter != null) {
        Image(
            painter = customPainter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape)
        )
        return
    }

    val ringBrush = androidx.compose.runtime.remember {
        Brush.sweepGradient(
            colors = listOf(ElectricCyan, NeonGreen, PureWhite, ElectricCyan)
        )
    }

    if (!animated) {
        Canvas(modifier = modifier) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            drawCircle(
                brush = ringBrush,
                radius = radius * 0.78f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            val spacing = radius * 0.24f
            for (idx in 0..2) {
                val step = idx - 1f
                val h = radius * (if (idx == 1) 0.28f else 0.16f)
                val x = center.x + step * spacing
                drawLine(
                    color = PureWhite,
                    start = Offset(x, center.y - h),
                    end = Offset(x, center.y + h),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "brand_emblem")
    val orbitAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing)
        ),
        label = "orbit"
    )
    val breathState = infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    Canvas(modifier = modifier) {
        val orbitAngle = orbitAngleState.value
        val breath = breathState.value
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        drawCircle(
            brush = ringBrush,
            radius = radius * 0.72f * breath,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )

        val arcR = radius * 0.88f
        drawArc(
            color = PureWhite.copy(alpha = 0.4f),
            startAngle = orbitAngle,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - arcR, center.y - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )

        val spacing = radius * 0.22f
        for (idx in 0..2) {
            val step = idx - 1f
            val phase = (orbitAngle * 0.05f) + idx * 0.9f
            val h = radius * (0.16f + 0.14f * abs(sin(phase))) * (if (idx == 1) 1.35f else 1f)
            val x = center.x + step * spacing
            drawLine(
                color = PureWhite,
                start = Offset(x, center.y - h),
                end = Offset(x, center.y + h),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun OmniVoiceLegalFooter(
    onOpenTermsPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    showPrivacy: Boolean = true,
    showVersion: Boolean = true,
    compact: Boolean = false
) {
    val termsLabel = stringResource(R.string.terms_conditions_label)
    val labelText = if (showPrivacy) "$termsLabel • Privacy" else termsLabel
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (compact) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onOpenTermsPrivacy)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("terms_privacy_link")
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CoolGraySecondary
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = DarkSlateSurface,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onOpenTermsPrivacy)
                    .testTag("terms_privacy_link")
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge,
                    color = OffWhitePrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        if (showVersion) {
            Text(
                text = BrandConfig.VERSION_STAMP,
                style = MaterialTheme.typography.labelSmall,
                color = CoolGraySecondary,
                modifier = Modifier.testTag("app_version_stamp")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsPrivacySheet(
    onDismiss: () -> Unit,
    focusPrivacy: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg,
        contentColor = OffWhitePrimary,
        modifier = Modifier.testTag("terms_privacy_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CyberMint,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.terms_privacy_sheet_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 20.sp,
                                lineHeight = 27.sp,
                                letterSpacing = 0.1.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = OffWhitePrimary
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                letterSpacing = 0.15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = CoolGraySecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = OffWhitePrimary
                    )
                }
            }

            HorizontalDivider(color = SlateBorder)

            LegalSectionCard(
                title = stringResource(R.string.terms_card_voice_title),
                body = stringResource(R.string.terms_card_voice_body),
                highlighted = false
            )
            LegalSectionCard(
                title = stringResource(R.string.terms_card_privacy_title),
                body = stringResource(R.string.terms_card_privacy_body),
                highlighted = focusPrivacy
            )
            LegalSectionCard(
                title = stringResource(R.string.terms_card_service_title),
                body = stringResource(R.string.terms_card_service_body, stringResource(R.string.app_name)),
                highlighted = false
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LegalSectionCard(
    title: String,
    body: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) OmniThemeColors.highlightCardSurface else DarkSlateSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) CyberMint.copy(alpha = 0.65f) else SlateBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 15.5.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = OffWhitePrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.5.sp,
                    lineHeight = 23.sp,
                    letterSpacing = 0.25.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = CoolGraySecondary
            )
        }
    }
}
