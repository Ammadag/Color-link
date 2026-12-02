package com.example.colorlink.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.colorlink.domain.model.DotShape

@Composable
fun ShapeGlyph(
    shape: DotShape,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f

        val strokeWidth = s * 0.15f
        val path = Path()

        when (shape) {
            DotShape.CIRCLE -> {
                drawCircle(color = color, radius = s * 0.4f, center = androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(strokeWidth))
            }
            DotShape.SQUARE -> {
                drawRect(
                    color = color,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - s * 0.35f, cy - s * 0.35f),
                    size = androidx.compose.ui.geometry.Size(s * 0.7f, s * 0.7f),
                    style = Stroke(strokeWidth)
                )
            }
            DotShape.DIAMOND -> {
                path.moveTo(cx, cy - s * 0.4f)
                path.lineTo(cx + s * 0.4f, cy)
                path.lineTo(cx, cy + s * 0.4f)
                path.lineTo(cx - s * 0.4f, cy)
                path.close()
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.TRIANGLE -> {
                path.moveTo(cx, cy - s * 0.35f)
                path.lineTo(cx + s * 0.4f, cy + s * 0.35f)
                path.lineTo(cx - s * 0.4f, cy + s * 0.35f)
                path.close()
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.STAR -> {
                val rOuter = s * 0.4f
                val rInner = s * 0.15f
                for (i in 0 until 10) {
                    val angle = i * kotlin.math.PI / 5 - kotlin.math.PI / 2
                    val r = if (i % 2 == 0) rOuter else rInner
                    val x = cx + r * kotlin.math.cos(angle).toFloat()
                    val y = cy + r * kotlin.math.sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.HEXAGON -> {
                for (i in 0 until 6) {
                    val angle = i * kotlin.math.PI / 3 - kotlin.math.PI / 2
                    val x = cx + s * 0.4f * kotlin.math.cos(angle).toFloat()
                    val y = cy + s * 0.4f * kotlin.math.sin(angle).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.PLUS -> {
                val offset = s * 0.15f
                val len = s * 0.4f
                path.moveTo(cx - offset, cy - len)
                path.lineTo(cx + offset, cy - len)
                path.lineTo(cx + offset, cy - offset)
                path.lineTo(cx + len, cy - offset)
                path.lineTo(cx + len, cy + offset)
                path.lineTo(cx + offset, cy + offset)
                path.lineTo(cx + offset, cy + len)
                path.lineTo(cx - offset, cy + len)
                path.lineTo(cx - offset, cy + offset)
                path.lineTo(cx - len, cy + offset)
                path.lineTo(cx - len, cy - offset)
                path.lineTo(cx - offset, cy - offset)
                path.close()
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.HEART -> {
                val top = cy - s * 0.2f
                path.moveTo(cx, cy + s * 0.4f)
                path.cubicTo(cx - s * 0.5f, cy, cx - s * 0.4f, cy - s * 0.4f, cx, top)
                path.cubicTo(cx + s * 0.4f, cy - s * 0.4f, cx + s * 0.5f, cy, cx, cy + s * 0.4f)
                drawPath(path, color, style = Stroke(strokeWidth))
            }
            DotShape.RING -> {
                drawCircle(color = color, radius = s * 0.3f, center = androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(strokeWidth))
                drawCircle(color = color, radius = s * 0.05f, center = androidx.compose.ui.geometry.Offset(cx, cy))
            }
            DotShape.CROSS -> {
                val len = s * 0.35f
                drawLine(color, androidx.compose.ui.geometry.Offset(cx - len, cy - len), androidx.compose.ui.geometry.Offset(cx + len, cy + len), strokeWidth)
                drawLine(color, androidx.compose.ui.geometry.Offset(cx - len, cy + len), androidx.compose.ui.geometry.Offset(cx + len, cy - len), strokeWidth)
            }
        }
    }
}
