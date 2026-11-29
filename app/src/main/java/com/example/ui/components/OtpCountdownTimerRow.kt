package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.CoolGraySecondary
import com.example.ui.theme.CyberMint
import kotlinx.coroutines.delay

/**
 * Isolated countdown timer row: only the inner [CountdownStatusText] leaf recomposes each second,
 * keeping parent OTP inputs, banners, and animations completely unaffected (zero frame drops).
 */
@Composable
fun OtpCountdownTimerRow(
    initialSeconds: Int = 30,
    resetTrigger: Int = 0,
    isSendingOtp: Boolean,
    onResendClick: () -> Unit
) {
    var localResetEpoch by remember { mutableIntStateOf(0) }
    val secondsLeftState = remember { mutableIntStateOf(initialSeconds) }
    val canResend by remember(isSendingOtp) {
        derivedStateOf { secondsLeftState.intValue == 0 && !isSendingOtp }
    }

    LaunchedEffect(initialSeconds, resetTrigger, localResetEpoch) {
        secondsLeftState.intValue = initialSeconds
        while (secondsLeftState.intValue > 0) {
            delay(1_000L)
            secondsLeftState.intValue = (secondsLeftState.intValue - 1).coerceAtLeast(0)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            secondsLeftState.intValue = 0
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CountdownStatusText(secondsProvider = { secondsLeftState.intValue })

        TextButton(
            onClick = {
                localResetEpoch += 1
                onResendClick()
            },
            enabled = canResend,
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(
                text = stringResource(R.string.otp_resend_cta),
                color = if (canResend) CyberMint else CoolGraySecondary.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CountdownStatusText(
    secondsProvider: () -> Int
) {
    val remaining = secondsProvider()
    val secText = remaining.toString().padStart(2, '0')
    Text(
        text = if (remaining > 0) {
            stringResource(R.string.otp_resend_in_format, secText)
        } else {
            stringResource(R.string.otp_didnt_receive)
        },
        style = MaterialTheme.typography.labelLarge,
        color = CoolGraySecondary
    )
}
