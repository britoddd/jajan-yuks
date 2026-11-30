package com.example.jajanyuks.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.jajanyuks.R // change to your app's package

// Fonts: copy res/font/*.ttf into app/src/main/res/font/
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private val Base = Typography()

private fun TextStyle.jakarta(
    weight: FontWeight? = null,
    size: Int? = null,
    line: Int? = null,
) = copy(
    fontFamily = PlusJakartaSans,
    fontWeight = weight ?: fontWeight,
    fontSize = size?.sp ?: fontSize,
    lineHeight = line?.sp ?: lineHeight,
)

// Scale from the design sheet. Styles not in the sheet keep the Material 3
// default sizes, but use Plus Jakarta Sans.
val JajanType = Typography(
    displayLarge = Base.displayLarge.jakarta(FontWeight.Bold),
    displayMedium = Base.displayMedium.jakarta(FontWeight.Bold),
    displaySmall = Base.displaySmall.jakarta(FontWeight.Bold, 34, 40),       // Display
    headlineLarge = Base.headlineLarge.jakarta(FontWeight.Bold),
    headlineMedium = Base.headlineMedium.jakarta(FontWeight.Bold),
    headlineSmall = Base.headlineSmall.jakarta(FontWeight.Bold, 24, 32),     // Headline
    titleLarge = Base.titleLarge.jakarta(FontWeight.Bold),
    titleMedium = Base.titleMedium.jakarta(FontWeight.Bold, 18, 24),         // Title
    titleSmall = Base.titleSmall.jakarta(FontWeight.Bold),
    bodyLarge = Base.bodyLarge.jakarta(FontWeight.Normal, 16, 24),           // Body
    bodyMedium = Base.bodyMedium.jakarta(FontWeight.Normal),
    bodySmall = Base.bodySmall.jakarta(FontWeight.Normal, 12, 16),           // Caption
    labelLarge = Base.labelLarge.jakarta(FontWeight.Bold, 14, 20),           // Label (buttons, chips)
    labelMedium = Base.labelMedium.jakarta(FontWeight.SemiBold),
    labelSmall = Base.labelSmall.jakarta(FontWeight.SemiBold),
)
