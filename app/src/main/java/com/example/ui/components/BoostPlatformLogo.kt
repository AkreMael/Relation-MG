package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BoostAdPlatform

@Composable
fun BoostPlatformLogo(
    platform: BoostAdPlatform,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = platform.displayLabel
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    } else {
        modifier.size(size)
    }
    Box(modifier = semanticsModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val minSide = minOf(w, h)
            when (platform) {
                BoostAdPlatform.FACEBOOK -> drawFacebookLogo(w, h, minSide)
                BoostAdPlatform.INSTAGRAM -> drawInstagramLogo(w, h, minSide)
                BoostAdPlatform.TIKTOK -> drawTikTokLogo(w, h, minSide)
                BoostAdPlatform.GOOGLE_ADS -> drawGoogleAdsLogo(w, h, minSide)
                BoostAdPlatform.WHATSAPP -> drawWhatsAppLogo(w, h, minSide)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFacebookLogo(
    w: Float,
    h: Float,
    minSide: Float
) {
    val radius = minSide / 2f
    val center = Offset(w / 2f, h / 2f)
    drawCircle(
        color = Color(0xFF1877F2),
        radius = radius,
        center = center
    )
    val fPath = Path().apply {
        moveTo(w * 0.56f, h * 0.99f)
        lineTo(w * 0.56f, h * 0.61f)
        lineTo(w * 0.69f, h * 0.61f)
        lineTo(w * 0.715f, h * 0.47f)
        lineTo(w * 0.56f, h * 0.47f)
        lineTo(w * 0.56f, h * 0.37f)
        cubicTo(
            w * 0.56f, h * 0.32f,
            w * 0.585f, h * 0.29f,
            w * 0.645f, h * 0.29f
        )
        lineTo(w * 0.72f, h * 0.29f)
        lineTo(w * 0.72f, h * 0.165f)
        cubicTo(
            w * 0.69f, h * 0.16f,
            w * 0.635f, h * 0.155f,
            w * 0.585f, h * 0.155f
        )
        cubicTo(
            w * 0.455f, h * 0.155f,
            w * 0.39f, h * 0.23f,
            w * 0.39f, h * 0.355f
        )
        lineTo(w * 0.39f, h * 0.47f)
        lineTo(w * 0.27f, h * 0.47f)
        lineTo(w * 0.27f, h * 0.61f)
        lineTo(w * 0.39f, h * 0.61f)
        lineTo(w * 0.39f, h * 0.99f)
        close()
    }
    drawPath(path = fPath, color = Color.White)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawInstagramLogo(
    w: Float,
    h: Float,
    minSide: Float
) {
    val corner = CornerRadius(minSide * 0.24f, minSide * 0.24f)
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFEDA75),
            Color(0xFFFA7E1E),
            Color(0xFFD62976),
            Color(0xFF962FBF),
            Color(0xFF4F5BD5)
        ),
        start = Offset(0f, h),
        end = Offset(w, 0f)
    )
    drawRoundRect(
        brush = gradient,
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = corner
    )
    val strokeW = minSide * 0.082f
    val pad = minSide * 0.20f
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(pad, pad),
        size = Size(w - pad * 2f, h - pad * 2f),
        cornerRadius = CornerRadius(minSide * 0.16f, minSide * 0.16f),
        style = Stroke(width = strokeW)
    )
    drawCircle(
        color = Color.White,
        radius = minSide * 0.155f,
        center = Offset(w / 2f, h / 2f),
        style = Stroke(width = strokeW)
    )
    drawCircle(
        color = Color.White,
        radius = minSide * 0.045f,
        center = Offset(w * 0.685f, h * 0.315f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTikTokLogo(
    w: Float,
    h: Float,
    minSide: Float
) {
    drawRoundRect(
        color = Color(0xFF010101),
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = CornerRadius(minSide * 0.24f, minSide * 0.24f)
    )

    fun notePath(dx: Float, dy: Float): Path {
        return Path().apply {
            moveTo(w * 0.56f + dx, h * 0.22f + dy)
            lineTo(w * 0.56f + dx, h * 0.61f + dy)
            cubicTo(
                w * 0.56f + dx, h * 0.72f + dy,
                w * 0.47f + dx, h * 0.79f + dy,
                w * 0.37f + dx, h * 0.78f + dy
            )
            cubicTo(
                w * 0.27f + dx, h * 0.77f + dy,
                w * 0.23f + dx, h * 0.68f + dy,
                w * 0.26f + dx, h * 0.60f + dy
            )
            cubicTo(
                w * 0.29f + dx, h * 0.52f + dy,
                w * 0.38f + dx, h * 0.49f + dy,
                w * 0.45f + dx, h * 0.52f + dy
            )
            lineTo(w * 0.45f + dx, h * 0.60f + dy)
            cubicTo(
                w * 0.40f + dx, h * 0.58f + dy,
                w * 0.35f + dx, h * 0.60f + dy,
                w * 0.34f + dx, h * 0.64f + dy
            )
            cubicTo(
                w * 0.33f + dx, h * 0.68f + dy,
                w * 0.36f + dx, h * 0.71f + dy,
                w * 0.40f + dx, h * 0.71f + dy
            )
            cubicTo(
                w * 0.45f + dx, h * 0.71f + dy,
                w * 0.48f + dx, h * 0.67f + dy,
                w * 0.48f + dx, h * 0.61f + dy
            )
            lineTo(w * 0.48f + dx, h * 0.22f + dy)
            lineTo(w * 0.56f + dx, h * 0.22f + dy)
            cubicTo(
                w * 0.58f + dx, h * 0.32f + dy,
                w * 0.65f + dx, h * 0.38f + dy,
                w * 0.74f + dx, h * 0.39f + dy
            )
            lineTo(w * 0.74f + dx, h * 0.47f + dy)
            cubicTo(
                w * 0.66f + dx, h * 0.46f + dy,
                w * 0.60f + dx, h * 0.43f + dy,
                w * 0.56f + dx, h * 0.38f + dy
            )
            close()
        }
    }

    val offsetPx = minSide * 0.032f
    drawPath(path = notePath(-offsetPx, -offsetPx), color = Color(0xFF25F4EE))
    drawPath(path = notePath(offsetPx, offsetPx), color = Color(0xFFFE2C55))
    drawPath(path = notePath(0f, 0f), color = Color.White)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGoogleAdsLogo(
    w: Float,
    h: Float,
    minSide: Float
) {
    drawRoundRect(
        color = Color.White,
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = CornerRadius(minSide * 0.24f, minSide * 0.24f)
    )
    drawRoundRect(
        color = Color(0xFFDADCE0),
        topLeft = Offset.Zero,
        size = Size(w, h),
        cornerRadius = CornerRadius(minSide * 0.24f, minSide * 0.24f),
        style = Stroke(width = minSide * 0.035f)
    )

    val legStroke = minSide * 0.21f
    val topCenter = Offset(w * 0.50f, h * 0.26f)
    val leftBottom = Offset(w * 0.27f, h * 0.73f)
    val rightBottom = Offset(w * 0.73f, h * 0.73f)

    // Left yellow leg
    drawLine(
        color = Color(0xFFFBBC04),
        start = topCenter,
        end = leftBottom,
        strokeWidth = legStroke,
        cap = StrokeCap.Round
    )
    // Right blue leg
    drawLine(
        color = Color(0xFF4285F4),
        start = topCenter,
        end = rightBottom,
        strokeWidth = legStroke,
        cap = StrokeCap.Round
    )
    // Bottom-left green circle accent
    drawCircle(
        color = Color(0xFF34A853),
        radius = legStroke * 0.52f,
        center = leftBottom
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWhatsAppLogo(
    w: Float,
    h: Float,
    minSide: Float
) {
    val radius = minSide / 2f
    drawCircle(
        color = Color(0xFF25D366),
        radius = radius,
        center = Offset(w / 2f, h / 2f)
    )
    val bubbleRadius = minSide * 0.29f
    val cx = w / 2f
    val cy = h * 0.485f
    val bubbleStroke = minSide * 0.068f
    drawCircle(
        color = Color.White,
        radius = bubbleRadius,
        center = Offset(cx, cy),
        style = Stroke(width = bubbleStroke)
    )
    // Speech bubble tail bottom-left
    val tailPath = Path().apply {
        moveTo(cx - bubbleRadius * 0.62f, cy + bubbleRadius * 0.62f)
        lineTo(cx - bubbleRadius * 1.05f, cy + bubbleRadius * 1.08f)
        lineTo(cx - bubbleRadius * 0.18f, cy + bubbleRadius * 0.88f)
        close()
    }
    drawPath(path = tailPath, color = Color.White)

    // Phone receiver curve inside bubble
    val phonePath = Path().apply {
        moveTo(cx - bubbleRadius * 0.36f, cy - bubbleRadius * 0.34f)
        cubicTo(
            cx - bubbleRadius * 0.46f, cy - bubbleRadius * 0.05f,
            cx - bubbleRadius * 0.08f, cy + bubbleRadius * 0.36f,
            cx + bubbleRadius * 0.36f, cy + bubbleRadius * 0.32f
        )
    }
    drawPath(
        path = phonePath,
        color = Color.White,
        style = Stroke(
            width = minSide * 0.092f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
