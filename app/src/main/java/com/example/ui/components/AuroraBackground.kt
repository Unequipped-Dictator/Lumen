package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.LumenCobalt
import com.example.ui.theme.LumenCyan
import com.example.ui.theme.LumenMagenta
import com.example.ui.theme.LumenVoid
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AuroraBackground(
    accentColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 14000 else 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 900),
        label = "aurora_accent"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(color = LumenVoid)

        // Subtle ambient top-right & bottom-center color blooms
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    LumenMagenta.copy(alpha = if (isPlaying) 0.24f else 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * (0.72f + 0.08f * sin(phase)), h * 0.16f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.72f + 0.08f * sin(phase)), h * 0.16f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedAccent.copy(alpha = if (isPlaying) 0.20f else 0.12f),
                    Color.Transparent
                ),
                center = Offset(w * (0.28f - 0.07f * sin(phase)), h * 0.34f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * (0.28f - 0.07f * sin(phase)), h * 0.34f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    LumenCobalt.copy(alpha = 0.26f),
                    Color.Transparent
                ),
                center = Offset(w * (0.50f + 0.12f * sin(phase + 1.4f)), h * 0.88f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.50f + 0.12f * sin(phase + 1.4f)), h * 0.88f)
        )

        // Flowing sinuous aurora wave ribbon (echoing the video's floating dock backdrop)
        val ribbons = listOf(
            Triple(LumenMagenta, 0.84f, 0.0f),
            Triple(LumenCyan, 0.86f, 1.8f),
            Triple(animatedAccent, 0.88f, 3.1f)
        )

        ribbons.forEachIndexed { idx, (color, baseYFrac, offset) ->
            val path = Path()
            val steps = 40
            val baseY = h * baseYFrac
            val amp = h * (0.045f + idx * 0.008f)

            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val y = baseY +
                    sin(t * 2.0 * PI + phase + offset).toFloat() * amp +
                    sin(t * 4.0 * PI - phase * 0.7f + idx).toFloat() * (amp * 0.32f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            // Wide soft glow pass
            drawPath(
                path = path,
                color = color.copy(alpha = if (isPlaying) 0.16f else 0.09f),
                style = Stroke(width = 68f, cap = StrokeCap.Round)
            )
            // Medium luminous ribbon pass
            drawPath(
                path = path,
                color = color.copy(alpha = if (isPlaying) 0.24f else 0.13f),
                style = Stroke(width = 18f, cap = StrokeCap.Round)
            )
            // Crisp specular thread
            drawPath(
                path = path,
                color = Color.White.copy(alpha = if (isPlaying) 0.14f else 0.07f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }
    }
}
