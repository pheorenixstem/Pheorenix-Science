package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObservatoryOutline

enum class ActiveAuthProvider {
    GOOGLE,
    MICROSOFT,
    META,
}

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

private val MicrosoftRed = Color(0xFFF25022)
private val MicrosoftGreen = Color(0xFF7FBA00)
private val MicrosoftBlue = Color(0xFF00A4EF)
private val MicrosoftYellow = Color(0xFFFFB900)

private val MetaBlueStart = Color(0xFF0081FB)
private val MetaBlueEnd = Color(0xFF0064E0)

/**
 * Reusable stack of federated auth buttons ("Continue with Google", "Continue with Microsoft",
 * "Continue with Meta") with an optional local-only "Continue as guest" button.
 */
@Composable
fun AuthProviderButtonStack(
    activeProvider: ActiveAuthProvider?,
    isCheckingSession: Boolean,
    onGoogleClick: () -> Unit,
    onMicrosoftClick: () -> Unit,
    onMetaClick: () -> Unit,
    onGuestClick: (() -> Unit)? = null,
    googleTestTag: String = "continue_with_google_button",
    microsoftTestTag: String = "continue_with_microsoft_button",
    metaTestTag: String = "continue_with_meta_button",
    guestTestTag: String = "continue_as_guest_button",
    modifier: Modifier = Modifier,
) {
    val isBusy = activeProvider != null || isCheckingSession

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Continue with Google (primary high-contrast button)
        Button(
            onClick = onGoogleClick,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(googleTestTag),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFF161B26),
                disabledContainerColor = Color.White.copy(alpha = 0.65f),
                disabledContentColor = Color(0xFF161B26).copy(alpha = 0.7f),
            ),
        ) {
            if (activeProvider == ActiveAuthProvider.GOOGLE || (isCheckingSession && activeProvider == null)) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = GoogleBlue,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isCheckingSession && activeProvider == null) "Checking session…" else "Connecting to Google…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                GoogleLogoMark(modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Continue with Google",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 2. Continue with Microsoft
        OutlinedButton(
            onClick = onMicrosoftClick,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(microsoftTestTag),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ObservatoryOutline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            ),
        ) {
            if (activeProvider == ActiveAuthProvider.MICROSOFT) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MicrosoftBlue,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Connecting to Microsoft…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                MicrosoftLogoMark(modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Continue with Microsoft",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 3. Continue with Meta
        OutlinedButton(
            onClick = onMetaClick,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag(metaTestTag),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MetaBlueStart.copy(alpha = 0.45f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            ),
        ) {
            if (activeProvider == ActiveAuthProvider.META) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MetaBlueStart,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Connecting to Meta…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                MetaLogoMark(modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continue with Meta",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 4. Optional OR divider + Continue as guest
        if (onGuestClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = ObservatoryOutline.copy(alpha = 0.6f),
                )
                Text(
                    text = "OR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = ObservatoryOutline.copy(alpha = 0.6f),
                )
            }

            OutlinedButton(
                onClick = onGuestClick,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag(guestTestTag),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ObservatoryOutline),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue as guest",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun GoogleLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Red (top-left to top-right)
        drawArc(
            color = GoogleRed,
            startAngle = -155f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
        // Yellow (left)
        drawArc(
            color = GoogleYellow,
            startAngle = 135f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
        // Green (bottom)
        drawArc(
            color = GoogleGreen,
            startAngle = 35f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
        // Blue (right arc)
        drawArc(
            color = GoogleBlue,
            startAngle = -12f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
        // Blue horizontal bar
        val barTop = size.height * 0.5f - strokeWidth * 0.45f
        drawRect(
            color = GoogleBlue,
            topLeft = Offset(size.width * 0.5f, barTop),
            size = Size(size.width * 0.48f, strokeWidth * 0.9f),
        )
    }
}

@Composable
private fun MicrosoftLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gap = size.minDimension * 0.1f
        val tile = (size.minDimension - gap) / 2f
        val r = CornerRadius(tile * 0.08f, tile * 0.08f)
        drawRoundRect(MicrosoftRed, Offset(0f, 0f), Size(tile, tile), r)
        drawRoundRect(MicrosoftGreen, Offset(tile + gap, 0f), Size(tile, tile), r)
        drawRoundRect(MicrosoftBlue, Offset(0f, tile + gap), Size(tile, tile), r)
        drawRoundRect(MicrosoftYellow, Offset(tile + gap, tile + gap), Size(tile, tile), r)
    }
}

@Composable
private fun MetaLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = h * 0.16f
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.50f)
            // Left loop
            cubicTo(
                w * 0.36f, h * 0.22f,
                w * 0.10f, h * 0.24f,
                w * 0.10f, h * 0.52f,
            )
            cubicTo(
                w * 0.10f, h * 0.78f,
                w * 0.32f, h * 0.80f,
                w * 0.50f, h * 0.50f,
            )
            // Right loop
            cubicTo(
                w * 0.68f, h * 0.20f,
                w * 0.90f, h * 0.24f,
                w * 0.90f, h * 0.52f,
            )
            cubicTo(
                w * 0.90f, h * 0.78f,
                w * 0.64f, h * 0.78f,
                w * 0.50f, h * 0.50f,
            )
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(MetaBlueStart, MetaBlueEnd),
                start = Offset(0f, h * 0.2f),
                end = Offset(w, h * 0.8f),
            ),
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
