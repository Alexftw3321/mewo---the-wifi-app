package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.input.ControllerProfile

enum class ControllerButtonKind {
    SOUTH,        // Cross (✕) / A
    EAST,         // Circle (○) / B
    WEST,         // Square (□) / X
    NORTH,        // Triangle (△) / Y
    LEFT_BUMPER,  // L1 / LB
    RIGHT_BUMPER  // R1 / RB
}

private val ButtonBgBlack = Color.Black
private val ButtonRimIdle = Color(0xFF424754)
private val ButtonRimTested = Color(0xFF8C94A8)

private val PsCrossBlue = Color(0xFF6EA8FF)
private val PsCircleRed = Color(0xFFFF6E6E)
private val PsSquarePink = Color(0xFFF48FB1)
private val PsTriangleGreen = Color(0xFF4BE0B0)

private val XboxGreen = Color(0xFF5BD471)
private val XboxRed = Color(0xFFFF6666)
private val XboxBlue = Color(0xFF55A2FF)
private val XboxYellow = Color(0xFFFFC13B)

@Composable
fun ControllerButtonBadge(
    profile: ControllerProfile,
    kind: ControllerButtonKind,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    isPressed: Boolean = false,
    isTested: Boolean = false,
    labelDescription: String? = null
) {
    val activeAccent = MaterialTheme.colorScheme.primary
    val effectiveDescription = labelDescription ?: when (kind) {
        ControllerButtonKind.SOUTH -> profile.southLabel
        ControllerButtonKind.EAST -> profile.eastLabel
        ControllerButtonKind.WEST -> profile.westLabel
        ControllerButtonKind.NORTH -> profile.northLabel
        ControllerButtonKind.LEFT_BUMPER -> profile.leftBumperLabel
        ControllerButtonKind.RIGHT_BUMPER -> profile.rightBumperLabel
    }

    val rimColor = when {
        isPressed -> activeAccent
        isTested -> ButtonRimTested
        else -> ButtonRimIdle
    }
    val rimWidthDp = if (isPressed) 2.dp else 1.dp

    if (kind == ControllerButtonKind.LEFT_BUMPER || kind == ControllerButtonKind.RIGHT_BUMPER) {
        val text = when (kind) {
            ControllerButtonKind.LEFT_BUMPER -> profile.leftBumperLabel.substringBefore(" /")
            ControllerButtonKind.RIGHT_BUMPER -> profile.rightBumperLabel.substringBefore(" /")
            else -> ""
        }
        Box(
            modifier = modifier
                .width((size.value * 1.55f).dp)
                .height((size.value * 0.85f).dp)
                .semantics { contentDescription = effectiveDescription }
                .testTag("controller_glyph_${kind.name.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val topRadius = this.size.height * 0.45f
                val corner = CornerRadius(topRadius, topRadius)
                drawRoundRect(
                    color = ButtonBgBlack,
                    topLeft = Offset.Zero,
                    size = this.size,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                    size = Size(this.size.width - 1.dp.toPx(), this.size.height - 1.dp.toPx()),
                    cornerRadius = corner,
                    style = Stroke(width = rimWidthDp.toPx())
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = if (isPressed) activeAccent else Color(0xFFF3F5FA),
                maxLines = 1
            )
        }
        return
    }

    val usePlayStationShapes = profile == ControllerProfile.PLAYSTATION || profile == ControllerProfile.GENERIC

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = effectiveDescription }
            .testTag("controller_glyph_${kind.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)

            drawCircle(
                color = ButtonBgBlack,
                radius = r - 0.5.dp.toPx(),
                center = c
            )
            drawCircle(
                color = rimColor,
                radius = r - 0.75.dp.toPx(),
                center = c,
                style = Stroke(width = rimWidthDp.toPx())
            )

            if (usePlayStationShapes) {
                val strokeW = (this.size.minDimension * 0.115f).coerceAtLeast(1.8.dp.toPx())
                val symR = r * 0.44f
                when (kind) {
                    ControllerButtonKind.SOUTH -> {
                        drawLine(
                            color = PsCrossBlue,
                            start = Offset(c.x - symR, c.y - symR),
                            end = Offset(c.x + symR, c.y + symR),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = PsCrossBlue,
                            start = Offset(c.x + symR, c.y - symR),
                            end = Offset(c.x - symR, c.y + symR),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }

                    ControllerButtonKind.EAST -> {
                        drawCircle(
                            color = PsCircleRed,
                            radius = symR * 1.02f,
                            center = c,
                            style = Stroke(width = strokeW)
                        )
                    }

                    ControllerButtonKind.WEST -> {
                        val side = symR * 1.85f
                        drawRoundRect(
                            color = PsSquarePink,
                            topLeft = Offset(c.x - side / 2f, c.y - side / 2f),
                            size = Size(side, side),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                            style = Stroke(width = strokeW, join = StrokeJoin.Round)
                        )
                    }

                    ControllerButtonKind.NORTH -> {
                        val tri = Path().apply {
                            moveTo(c.x, c.y - symR * 1.06f)
                            lineTo(c.x + symR * 1.02f, c.y + symR * 0.82f)
                            lineTo(c.x - symR * 1.02f, c.y + symR * 0.82f)
                            close()
                        }
                        drawPath(
                            path = tri,
                            color = PsTriangleGreen,
                            style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round)
                        )
                    }

                    else -> Unit
                }
            }
        }

        if (!usePlayStationShapes) {
            val (letter, tint) = when (profile) {
                ControllerProfile.XBOX -> when (kind) {
                    ControllerButtonKind.SOUTH -> "A" to XboxGreen
                    ControllerButtonKind.EAST -> "B" to XboxRed
                    ControllerButtonKind.WEST -> "X" to XboxBlue
                    ControllerButtonKind.NORTH -> "Y" to XboxYellow
                    else -> "" to Color.White
                }
                ControllerProfile.NINTENDO -> when (kind) {
                    ControllerButtonKind.SOUTH -> "B" to Color(0xFFF3F5FA)
                    ControllerButtonKind.EAST -> "A" to Color(0xFFF3F5FA)
                    ControllerButtonKind.WEST -> "Y" to Color(0xFFF3F5FA)
                    ControllerButtonKind.NORTH -> "X" to Color(0xFFF3F5FA)
                    else -> "" to Color.White
                }
                else -> "" to Color.White
            }
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (size.value * 0.50f).sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = tint
            )
        }
    }
}
