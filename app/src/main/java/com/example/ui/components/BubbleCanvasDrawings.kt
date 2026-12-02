package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.AimTrajectory
import com.example.game.BubbleColor
import com.example.game.BubblePhysicsEngine
import com.example.game.SpecialBubbleType
import com.example.ui.theme.CandyMagenta
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun DrawScope.drawGlossyBubble(
    center: Offset,
    radius: Float,
    bubbleColor: BubbleColor,
    special: SpecialBubbleType = SpecialBubbleType.NONE,
    showSymbol: Boolean = false,
    alpha: Float = 1f,
    scale: Float = 1f,
    targetHighlight: Float = 0f
) {
    val r = radius * scale
    if (r <= 1f || alpha <= 0.01f) return

    if (targetHighlight > 0f) {
        drawCircle(
            color = Color.White.copy(alpha = 0.35f * targetHighlight * alpha),
            radius = r * (1.12f + 0.08f * targetHighlight),
            center = center,
            style = Stroke(width = (r * 0.12f).coerceAtLeast(2f))
        )
    }

    when (special) {
        SpecialBubbleType.BOMB -> {
            drawCircle(
                color = ElectricGold.copy(alpha = 0.28f * alpha),
                radius = r * 1.25f,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4A4E69).copy(alpha = alpha),
                        Color(0xFF1B1D30).copy(alpha = alpha),
                        Color(0xFF0A0B14).copy(alpha = alpha)
                    ),
                    center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                    radius = r * 1.35f
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = ElectricGold.copy(alpha = 0.85f * alpha),
                radius = r * 0.88f,
                center = center,
                style = Stroke(width = r * 0.1f)
            )
            drawStarSymbol(center, r * 0.48f, ElectricGold.copy(alpha = alpha), points = 8)
            drawCircle(
                color = Color.White.copy(alpha = 0.45f * alpha),
                radius = r * 0.22f,
                center = Offset(center.x - r * 0.32f, center.y - r * 0.32f)
            )
            return
        }

        SpecialBubbleType.COLOR_BOMB -> {
            // Vivid multi-color plasma aura + crosshair wipeout core
            drawCircle(
                color = CandyMagenta.copy(alpha = 0.30f * alpha),
                radius = r * 1.28f,
                center = center
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        BubbleColor.RED.baseColor.copy(alpha = alpha),
                        BubbleColor.AMBER.baseColor.copy(alpha = alpha),
                        BubbleColor.EMERALD.baseColor.copy(alpha = alpha),
                        BubbleColor.CYAN.baseColor.copy(alpha = alpha),
                        BubbleColor.VIOLET.baseColor.copy(alpha = alpha),
                        BubbleColor.RED.baseColor.copy(alpha = alpha)
                    ),
                    center = center
                ),
                radius = r * 0.96f,
                center = center
            )
            drawCircle(
                color = Color(0xFF121536).copy(alpha = 0.86f * alpha),
                radius = r * 0.62f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f * alpha),
                radius = r * 0.62f,
                center = center,
                style = Stroke(width = (r * 0.08f).coerceAtLeast(1.8f))
            )
            // Target crosshair inside core
            val ch = r * 0.36f
            val sw = (r * 0.09f).coerceAtLeast(2f)
            drawLine(
                color = ElectricGold.copy(alpha = alpha),
                start = Offset(center.x - ch, center.y),
                end = Offset(center.x + ch, center.y),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ElectricGold.copy(alpha = alpha),
                start = Offset(center.x, center.y - ch),
                end = Offset(center.x, center.y + ch),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f * alpha),
                radius = r * 0.14f,
                center = center
            )
            return
        }

        SpecialBubbleType.RAINBOW -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.25f * alpha),
                radius = r * 1.22f,
                center = center
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        BubbleColor.RED.baseColor.copy(alpha = alpha),
                        BubbleColor.AMBER.baseColor.copy(alpha = alpha),
                        BubbleColor.EMERALD.baseColor.copy(alpha = alpha),
                        BubbleColor.CYAN.baseColor.copy(alpha = alpha),
                        BubbleColor.VIOLET.baseColor.copy(alpha = alpha),
                        BubbleColor.RED.baseColor.copy(alpha = alpha)
                    ),
                    center = center
                ),
                radius = r,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f * alpha),
                        Color.White.copy(alpha = 0.0f)
                    ),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 0.9f
                ),
                radius = r,
                center = center
            )
            drawStarSymbol(center, r * 0.44f, Color.White.copy(alpha = 0.95f * alpha), points = 5)
            return
        }

        SpecialBubbleType.NONE -> Unit
    }

    // Subtle drop shadow / outer glow
    drawCircle(
        color = bubbleColor.darkColor.copy(alpha = 0.35f * alpha),
        radius = r * 1.03f,
        center = Offset(center.x, center.y + r * 0.08f)
    )

    // Main 3D sphere gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                bubbleColor.lightColor.copy(alpha = alpha),
                bubbleColor.baseColor.copy(alpha = alpha),
                bubbleColor.darkColor.copy(alpha = alpha)
            ),
            center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
            radius = r * 1.38f
        ),
        radius = r * 0.96f,
        center = center
    )

    // Crisp rim sheen
    drawCircle(
        color = Color.White.copy(alpha = 0.28f * alpha),
        radius = r * 0.93f,
        center = center,
        style = Stroke(width = (r * 0.07f).coerceAtLeast(1f))
    )

    // Primary glossy specular highlight
    drawOval(
        color = Color.White.copy(alpha = 0.72f * alpha),
        topLeft = Offset(center.x - r * 0.52f, center.y - r * 0.58f),
        size = Size(r * 0.42f, r * 0.26f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.46f * alpha),
        radius = r * 0.1f,
        center = Offset(center.x - r * 0.18f, center.y - r * 0.52f)
    )

    if (showSymbol) {
        drawAccessibilitySymbol(center, r * 0.42f, bubbleColor, alpha)
    }
}

private fun DrawScope.drawAccessibilitySymbol(
    center: Offset,
    size: Float,
    color: BubbleColor,
    alpha: Float
) {
    val stroke = Stroke(width = (size * 0.24f).coerceAtLeast(2f), cap = StrokeCap.Round)
    val tint = Color.White.copy(alpha = 0.88f * alpha)
    when (color) {
        BubbleColor.RED -> {
            val path = Path().apply {
                moveTo(center.x, center.y - size)
                lineTo(center.x + size, center.y)
                lineTo(center.x, center.y + size)
                lineTo(center.x - size, center.y)
                close()
            }
            drawPath(path, color = tint, style = stroke)
        }

        BubbleColor.AMBER -> {
            drawStarSymbol(center, size, tint, points = 5)
        }

        BubbleColor.EMERALD -> {
            val path = Path().apply {
                moveTo(center.x, center.y - size)
                lineTo(center.x + size * 0.9f, center.y + size * 0.75f)
                lineTo(center.x - size * 0.9f, center.y + size * 0.75f)
                close()
            }
            drawPath(path, color = tint, style = stroke)
        }

        BubbleColor.CYAN -> {
            drawCircle(color = tint, radius = size * 0.72f, center = center, style = stroke)
        }

        BubbleColor.VIOLET -> {
            drawLine(
                color = tint,
                start = Offset(center.x - size * 0.75f, center.y),
                end = Offset(center.x + size * 0.75f, center.y),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(center.x, center.y - size * 0.75f),
                end = Offset(center.x, center.y + size * 0.75f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }

        BubbleColor.ORANGE -> {
            drawRect(
                color = tint,
                topLeft = Offset(center.x - size * 0.65f, center.y - size * 0.65f),
                size = Size(size * 1.3f, size * 1.3f),
                style = stroke
            )
        }
    }
}

private fun DrawScope.drawStarSymbol(
    center: Offset,
    outerRadius: Float,
    color: Color,
    points: Int
) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    val totalSteps = points * 2
    for (i in 0 until totalSteps) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + (i * PI / points)
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color = color)
}

fun DrawScope.drawAimingTrajectory(
    trajectory: AimTrajectory,
    bubbleRadius: Float,
    bubbleColor: BubbleColor,
    special: SpecialBubbleType,
    topRowParity: Int,
    pulsePhase: Float
) {
    val pts = trajectory.points
    if (pts.size < 2) return

    val dotColor = when (special) {
        SpecialBubbleType.BOMB -> ElectricGold
        SpecialBubbleType.COLOR_BOMB -> CandyMagenta
        SpecialBubbleType.RAINBOW -> Color.White
        SpecialBubbleType.NONE -> bubbleColor.lightColor
    }

    val dotSpacing = (bubbleRadius * 0.88f).coerceAtLeast(12f)
    var accumulated = 0f

    for (i in 0 until pts.size - 1) {
        val (x1, y1) = pts[i]
        val (x2, y2) = pts[i + 1]
        val segLen = hypot(x2 - x1, y2 - y1)
        if (segLen <= 1f) continue
        val ux = (x2 - x1) / segLen
        val uy = (y2 - y1) / segLen

        var dist = (dotSpacing - (accumulated % dotSpacing)) % dotSpacing
        if (dist < 4f && i == 0) dist = bubbleRadius * 1.1f
        while (dist <= segLen) {
            val px = x1 + ux * dist
            val py = y1 + uy * dist
            val fade = (1f - (i * 0.22f)).coerceIn(0.35f, 1f)
            drawCircle(
                color = dotColor.copy(alpha = 0.85f * fade),
                radius = (bubbleRadius * 0.13f).coerceIn(3f, 6f),
                center = Offset(px, py)
            )
            dist += dotSpacing
        }
        accumulated += segLen
    }

    trajectory.landingCell?.let { cell ->
        val (tx, ty) = BubblePhysicsEngine.cellToCenter(cell.row, cell.col, bubbleRadius, topRowParity)
        val ringScale = 0.85f + 0.12f * sin(pulsePhase * 2f * PI.toFloat())
        drawCircle(
            color = dotColor.copy(alpha = 0.25f),
            radius = bubbleRadius * ringScale,
            center = Offset(tx, ty)
        )
        drawCircle(
            color = dotColor.copy(alpha = 0.78f),
            radius = bubbleRadius * ringScale,
            center = Offset(tx, ty),
            style = Stroke(width = 2.5f)
        )
    }
}

fun DrawScope.drawCannonTurret(
    origin: Offset,
    angleRad: Float,
    bubbleRadius: Float,
    recoil: Float
) {
    val degrees = (angleRad * 180f / PI.toFloat()) + 90f
    val recoilOffset = recoil * bubbleRadius * 0.35f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF313A75), Color(0xFF161B3D)),
            center = origin,
            radius = bubbleRadius * 1.5f
        ),
        radius = bubbleRadius * 1.42f,
        center = origin
    )
    drawCircle(
        color = NeonCyan.copy(alpha = 0.5f),
        radius = bubbleRadius * 1.42f,
        center = origin,
        style = Stroke(width = 2.5f)
    )

    rotate(degrees = degrees, pivot = origin) {
        val barrelWidth = bubbleRadius * 1.18f
        val barrelHeight = bubbleRadius * 2.05f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF4754A6), Color(0xFF232B5E))
            ),
            topLeft = Offset(
                origin.x - barrelWidth / 2f,
                origin.y - barrelHeight + recoilOffset
            ),
            size = Size(barrelWidth, barrelHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barrelWidth * 0.35f)
        )
        drawRoundRect(
            color = NeonCyan.copy(alpha = 0.7f),
            topLeft = Offset(
                origin.x - barrelWidth / 2f,
                origin.y - barrelHeight + recoilOffset
            ),
            size = Size(barrelWidth, barrelHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barrelWidth * 0.35f),
            style = Stroke(width = 2f)
        )
    }
}
