package com.example.core.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws an understated Islamic 8-pointed Rub el Hizb geometric watermark in the background
 * of hero cards or compass views for Material 3 Expressive surface depth.
 */
fun Modifier.islamicStarWatermark(
    color: Color,
    alpha: Float = 0.08f,
    centerBiasX: Float = 0.88f,
    centerBiasY: Float = 0.28f,
    scaleFactor: Float = 0.72f
): Modifier = drawWithCache {
    val cx = size.width * centerBiasX
    val cy = size.height * centerBiasY
    val radius = min(size.width, size.height) * scaleFactor
    val strokeColor = color.copy(alpha = alpha)
    val squareStroke = Stroke(width = 2.5f)
    val ringStroke = Stroke(width = 1.5f)
    val center = Offset(cx, cy)

    val squarePaths = List(2) { squareIndex ->
        val rotationOffset = squareIndex * (PI / 4.0)
        Path().apply {
            for (corner in 0..3) {
                val angle = rotationOffset + corner * (PI / 2.0)
                val x = cx + radius * cos(angle).toFloat()
                val y = cy + radius * sin(angle).toFloat()
                if (corner == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    onDrawBehind {
        for (i in squarePaths.indices) {
            drawPath(squarePaths[i], color = strokeColor, style = squareStroke)
        }
        drawCircle(
            color = strokeColor,
            radius = radius * 0.58f,
            center = center,
            style = ringStroke
        )
        drawCircle(
            color = strokeColor,
            radius = radius * 0.34f,
            center = center,
            style = ringStroke
        )
    }
}
