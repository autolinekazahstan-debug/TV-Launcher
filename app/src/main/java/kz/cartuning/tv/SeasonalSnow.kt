package kz.cartuning.tv

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

val LocalSnowAccumulation = compositionLocalOf { 0f }

@Composable
fun SeasonalSnowLayer(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) {
        CompositionLocalProvider(LocalSnowAccumulation provides 0f) {}
        return
    }

    val transition = rememberInfiniteTransition(label = "winter-snow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 42000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow-cycle"
    )

    // Snow builds up, then Santa clears it before the next snowfall cycle.
    val accumulation = when {
        phase < 0.68f -> (phase / 0.68f).coerceIn(0f, 1f)
        phase < 0.94f -> (1f - (phase - 0.68f) / 0.26f).coerceIn(0f, 1f)
        else -> 0f
    }

    CompositionLocalProvider(LocalSnowAccumulation provides accumulation) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // A restrained snowfall layer, drawn above content without intercepting remote input.
            for (i in 0 until 58) {
                val seed = i * 73.17f
                val xBase = (seed * 19.37f) % w
                val speed = 0.18f + (i % 5) * 0.075f
                val y = ((seed * 7.9f + phase * h * speed * 2.8f) % (h + 30f)) - 15f
                val sway = sin((phase * 2.0 * PI + i).toFloat()) * (4f + (i % 4) * 2f)
                val radius = 1.1f + (i % 3) * 0.65f
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f + (i % 4) * 0.09f),
                    radius = radius,
                    center = Offset(xBase + sway, y)
                )
            }

            // Soft snow drift along the lower edge grows and is swept away by Santa.
            if (accumulation > 0.02f) {
                val driftHeight = 2f + accumulation * 12f
                drawOval(
                    color = Color(0xDDEAF4FF),
                    topLeft = Offset(0f, h - driftHeight),
                    size = Size(w, driftHeight + 8f)
                )
            }

            if (phase in 0.68f..0.94f) {
                val santaProgress = ((phase - 0.68f) / 0.26f).coerceIn(0f, 1f)
                val santaX = -52f + (w + 104f) * santaProgress
                drawSantaWithShovel(
                    center = Offset(santaX, h - 27f),
                    scale = 0.72f
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSantaWithShovel(
    center: Offset,
    scale: Float
) {
    val s = scale
    // Small friendly Santa: red coat, face, hat and a moving-looking shovel.
    drawRoundRect(
        color = Color(0xFFB92E35),
        topLeft = Offset(center.x - 11f * s, center.y - 20f * s),
        size = Size(22f * s, 27f * s),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(7f * s)
    )
    drawCircle(Color(0xFFFFD8B7), 8f * s, Offset(center.x, center.y - 27f * s))
    drawCircle(Color.White, 8.5f * s, Offset(center.x, center.y - 34f * s))
    val hat = Path().apply {
        moveTo(center.x - 8f * s, center.y - 34f * s)
        lineTo(center.x + 7f * s, center.y - 34f * s)
        lineTo(center.x + 3f * s, center.y - 47f * s)
        close()
    }
    drawPath(hat, Color(0xFFC7353B))
    drawCircle(Color.White, 3f * s, Offset(center.x + 3f * s, center.y - 47f * s))
    drawLine(
        color = Color(0xFF8B6A4B),
        start = Offset(center.x + 9f * s, center.y - 12f * s),
        end = Offset(center.x + 22f * s, center.y + 4f * s),
        strokeWidth = 2.5f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFB9C7D2),
        start = Offset(center.x + 17f * s, center.y + 1f * s),
        end = Offset(center.x + 27f * s, center.y + 1f * s),
        strokeWidth = 4f * s,
        cap = StrokeCap.Round
    )
}
