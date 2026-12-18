package com.example.fitlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.fitlog.data.MuscleActivation
import com.example.fitlog.data.MuscleMapResolver
import com.example.fitlog.data.MuscleRegion

private val PrimaryMuscleColor = Color(0xFFF43F5E)
private val SecondaryMuscleColor = Color(0xFFF59E0B)

@Composable
fun MuscleDiagramCard(
    exerciseName: String,
    muscleGroup: String,
    targetMuscles: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val activation = remember(targetMuscles, muscleGroup) {
        MuscleMapResolver.resolve(targetMuscles, muscleGroup)
    }
    val bodyBaseColor = MaterialTheme.colorScheme.outlineVariant
    val inactiveMuscleColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val figureHeight: Dp = if (compact) 128.dp else 156.dp
    val figureWidth: Dp = if (compact) 72.dp else 88.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Front & Back body silhouettes
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(
                        modifier = Modifier
                            .width(figureWidth)
                            .height(figureHeight)
                    ) {
                        drawFrontBody(
                            activation = activation,
                            baseColor = bodyBaseColor,
                            inactiveColor = inactiveMuscleColor
                        )
                    }
                    Text(
                        text = "正面",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(
                        modifier = Modifier
                            .width(figureWidth)
                            .height(figureHeight)
                    ) {
                        drawBackBody(
                            activation = activation,
                            baseColor = bodyBaseColor,
                            inactiveColor = inactiveMuscleColor
                        )
                    }
                    Text(
                        text = "背面",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Legend column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "发力部位图例",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!compact) {
                    Text(
                        text = "$exerciseName ($muscleGroup)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LegendRow(
                    dotColor = PrimaryMuscleColor,
                    title = "主发力",
                    detail = activation.primaryLabels.joinToString("、").ifBlank { muscleGroup }
                )
                if (activation.secondaryLabels.isNotEmpty()) {
                    LegendRow(
                        dotColor = SecondaryMuscleColor,
                        title = "协同肌",
                        detail = activation.secondaryLabels.joinToString("、")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(inactiveMuscleColor, CircleShape)
                    )
                    Text(
                        text = "未直接涉及",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendRow(dotColor: Color, title: String, detail: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(9.dp)
                .background(dotColor, CircleShape)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun regionColor(
    region: MuscleRegion,
    activation: MuscleActivation,
    inactiveColor: Color
): Color {
    return when {
        region in activation.primary -> PrimaryMuscleColor
        region in activation.secondary -> SecondaryMuscleColor
        else -> inactiveColor
    }
}

private fun DrawScope.drawSilhouetteBase(baseColor: Color) {
    val sx = size.width / 100f
    val sy = size.height / 190f
    fun x(v: Float) = v * sx
    fun y(v: Float) = v * sy

    // Head
    drawOval(
        color = baseColor,
        topLeft = Offset(x(40f), y(6f)),
        size = Size(x(20f), y(24f))
    )
    // Neck
    drawRoundRect(
        color = baseColor,
        topLeft = Offset(x(44.5f), y(28f)),
        size = Size(x(11f), y(10f)),
        cornerRadius = CornerRadius(x(3f), y(3f))
    )
    // Torso
    val torso = Path().apply {
        moveTo(x(27f), y(38f))
        lineTo(x(73f), y(38f))
        lineTo(x(67f), y(94f))
        lineTo(x(68f), y(108f))
        lineTo(x(32f), y(108f))
        lineTo(x(33f), y(94f))
        close()
    }
    drawPath(torso, color = baseColor)

    // Left & Right Arms
    val leftArm = Path().apply {
        moveTo(x(27f), y(39f))
        lineTo(x(18f), y(45f))
        lineTo(x(10f), y(104f))
        lineTo(x(18f), y(106f))
        lineTo(x(28f), y(66f))
        close()
    }
    val rightArm = Path().apply {
        moveTo(x(73f), y(39f))
        lineTo(x(82f), y(45f))
        lineTo(x(90f), y(104f))
        lineTo(x(82f), y(106f))
        lineTo(x(72f), y(66f))
        close()
    }
    drawPath(leftArm, color = baseColor)
    drawPath(rightArm, color = baseColor)

    // Left & Right Legs
    val leftLeg = Path().apply {
        moveTo(x(32f), y(106f))
        lineTo(x(48.5f), y(106f))
        lineTo(x(46f), y(182f))
        lineTo(x(36f), y(182f))
        close()
    }
    val rightLeg = Path().apply {
        moveTo(x(51.5f), y(106f))
        lineTo(x(68f), y(106f))
        lineTo(x(64f), y(182f))
        lineTo(x(54f), y(182f))
        close()
    }
    drawPath(leftLeg, color = baseColor)
    drawPath(rightLeg, color = baseColor)
}

private fun DrawScope.drawFrontBody(
    activation: MuscleActivation,
    baseColor: Color,
    inactiveColor: Color
) {
    drawSilhouetteBase(baseColor)

    val sx = size.width / 100f
    val sy = size.height / 190f
    fun x(v: Float) = v * sx
    fun y(v: Float) = v * sy

    // Upper traps visible from front
    val trapColor = regionColor(MuscleRegion.TRAPS, activation, inactiveColor)
    drawOval(trapColor, Offset(x(34f), y(33f)), Size(x(11f), y(7f)))
    drawOval(trapColor, Offset(x(55f), y(33f)), Size(x(11f), y(7f)))

    // Chest (left & right pecs)
    val chestColor = regionColor(MuscleRegion.CHEST, activation, inactiveColor)
    drawRoundRect(
        color = chestColor,
        topLeft = Offset(x(32f), y(43f)),
        size = Size(x(16.5f), y(18f)),
        cornerRadius = CornerRadius(x(6f), y(6f))
    )
    drawRoundRect(
        color = chestColor,
        topLeft = Offset(x(51.5f), y(43f)),
        size = Size(x(16.5f), y(18f)),
        cornerRadius = CornerRadius(x(6f), y(6f))
    )

    // Side Delts (outer caps)
    val sideDeltColor = regionColor(MuscleRegion.SHOULDER_SIDE, activation, inactiveColor)
    drawOval(sideDeltColor, Offset(x(18f), y(41f)), Size(x(8f), y(14f)))
    drawOval(sideDeltColor, Offset(x(74f), y(41f)), Size(x(8f), y(14f)))

    // Front Delts (inner caps)
    val frontDeltColor = regionColor(MuscleRegion.SHOULDER_FRONT, activation, inactiveColor)
    drawOval(frontDeltColor, Offset(x(24f), y(41f)), Size(x(9f), y(13f)))
    drawOval(frontDeltColor, Offset(x(67f), y(41f)), Size(x(9f), y(13f)))

    // Biceps
    val bicepsColor = regionColor(MuscleRegion.BICEPS, activation, inactiveColor)
    drawOval(bicepsColor, Offset(x(17f), y(56f)), Size(x(8.5f), y(19f)))
    drawOval(bicepsColor, Offset(x(74.5f), y(56f)), Size(x(8.5f), y(19f)))

    // Forearms
    val forearmColor = regionColor(MuscleRegion.FOREARMS, activation, inactiveColor)
    drawOval(forearmColor, Offset(x(13f), y(77f)), Size(x(7.5f), y(21f)))
    drawOval(forearmColor, Offset(x(79.5f), y(77f)), Size(x(7.5f), y(21f)))

    // Abs (6-pack style blocks)
    val absColor = regionColor(MuscleRegion.ABS, activation, inactiveColor)
    for (row in 0..2) {
        val top = 64f + row * 12f
        drawRoundRect(
            color = absColor,
            topLeft = Offset(x(39f), y(top)),
            size = Size(x(9.5f), y(9.5f)),
            cornerRadius = CornerRadius(x(3f), y(3f))
        )
        drawRoundRect(
            color = absColor,
            topLeft = Offset(x(51.5f), y(top)),
            size = Size(x(9.5f), y(9.5f)),
            cornerRadius = CornerRadius(x(3f), y(3f))
        )
    }

    // Quads
    val quadsColor = regionColor(MuscleRegion.QUADS, activation, inactiveColor)
    drawOval(quadsColor, Offset(x(33.5f), y(109f)), Size(x(14f), y(35f)))
    drawOval(quadsColor, Offset(x(52.5f), y(109f)), Size(x(14f), y(35f)))

    // Calves (lower legs)
    val calvesColor = regionColor(MuscleRegion.CALVES, activation, inactiveColor)
    drawOval(calvesColor, Offset(x(36.5f), y(150f)), Size(x(9f), y(24f)))
    drawOval(calvesColor, Offset(x(54.5f), y(150f)), Size(x(9f), y(24f)))
}

private fun DrawScope.drawBackBody(
    activation: MuscleActivation,
    baseColor: Color,
    inactiveColor: Color
) {
    drawSilhouetteBase(baseColor)

    val sx = size.width / 100f
    val sy = size.height / 190f
    fun x(v: Float) = v * sx
    fun y(v: Float) = v * sy

    // Traps (diamond upper back)
    val trapsColor = regionColor(MuscleRegion.TRAPS, activation, inactiveColor)
    val trapsPath = Path().apply {
        moveTo(x(50f), y(33f))
        lineTo(x(66f), y(43f))
        lineTo(x(50f), y(64f))
        lineTo(x(34f), y(43f))
        close()
    }
    drawPath(trapsPath, color = trapsColor)

    // Rear Delts
    val rearDeltColor = regionColor(MuscleRegion.SHOULDER_REAR, activation, inactiveColor)
    drawOval(rearDeltColor, Offset(x(21f), y(41f)), Size(x(11f), y(13f)))
    drawOval(rearDeltColor, Offset(x(68f), y(41f)), Size(x(11f), y(13f)))

    // Lats (V-taper wings)
    val latsColor = regionColor(MuscleRegion.LATS, activation, inactiveColor)
    val leftLat = Path().apply {
        moveTo(x(31f), y(53f))
        lineTo(x(43f), y(60f))
        lineTo(x(41f), y(84f))
        lineTo(x(33f), y(77f))
        close()
    }
    val rightLat = Path().apply {
        moveTo(x(69f), y(53f))
        lineTo(x(57f), y(60f))
        lineTo(x(59f), y(84f))
        lineTo(x(67f), y(77f))
        close()
    }
    drawPath(leftLat, color = latsColor)
    drawPath(rightLat, color = latsColor)

    // Mid / Lower Back (rhomboids + erector spinae)
    val midBackColor = regionColor(MuscleRegion.MID_BACK, activation, inactiveColor)
    drawRoundRect(
        color = midBackColor,
        topLeft = Offset(x(43.5f), y(62f)),
        size = Size(x(13f), y(31f)),
        cornerRadius = CornerRadius(x(5f), y(5f))
    )

    // Triceps
    val tricepsColor = regionColor(MuscleRegion.TRICEPS, activation, inactiveColor)
    drawOval(tricepsColor, Offset(x(17f), y(56f)), Size(x(8.5f), y(20f)))
    drawOval(tricepsColor, Offset(x(74.5f), y(56f)), Size(x(8.5f), y(20f)))

    // Forearms
    val forearmColor = regionColor(MuscleRegion.FOREARMS, activation, inactiveColor)
    drawOval(forearmColor, Offset(x(13f), y(78f)), Size(x(7.5f), y(20f)))
    drawOval(forearmColor, Offset(x(79.5f), y(78f)), Size(x(7.5f), y(20f)))

    // Glutes
    val glutesColor = regionColor(MuscleRegion.GLUTES, activation, inactiveColor)
    drawOval(glutesColor, Offset(x(33f), y(95f)), Size(x(16f), y(21f)))
    drawOval(glutesColor, Offset(x(51f), y(95f)), Size(x(16f), y(21f)))

    // Hamstrings
    val hamstringsColor = regionColor(MuscleRegion.HAMSTRINGS, activation, inactiveColor)
    drawOval(hamstringsColor, Offset(x(34.5f), y(118f)), Size(x(13f), y(29f)))
    drawOval(hamstringsColor, Offset(x(52.5f), y(118f)), Size(x(13f), y(29f)))

    // Calves
    val calvesColor = regionColor(MuscleRegion.CALVES, activation, inactiveColor)
    drawOval(calvesColor, Offset(x(36.5f), y(150f)), Size(x(9.5f), y(25f)))
    drawOval(calvesColor, Offset(x(54f), y(150f)), Size(x(9.5f), y(25f)))
}
