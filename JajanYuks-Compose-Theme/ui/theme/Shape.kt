package com.example.jajanyuks.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val JajanShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),     // thumbnails
    medium = RoundedCornerShape(12.dp),   // cards, search bar, buttons
    large = RoundedCornerShape(16.dp),    // bottom sheets, map card
    extraLarge = RoundedCornerShape(28.dp),
)
// Chips, badges and the nav indicator use a full pill: CircleShape / RoundedCornerShape(50)
