package com.repduels.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object RepDuelsShapes {
    val None = RoundedCornerShape(0.dp)
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(16.dp)
    val Large = RoundedCornerShape(24.dp)
    val Full = RoundedCornerShape(9999.dp)
    val Circle = CircleShape
}

val RepDuelsMaterialShapes = Shapes(
    extraSmall = RepDuelsShapes.None,
    small = RepDuelsShapes.Small,
    medium = RepDuelsShapes.Medium,
    large = RepDuelsShapes.Large,
    extraLarge = RepDuelsShapes.Large
)

