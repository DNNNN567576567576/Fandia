package app.fandia.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.fandia.R

@OptIn(ExperimentalTextApi::class)
private fun family(res: Int) = FontFamily(
    Font(res, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(res, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
)

private val Serif = family(R.font.noto_serif_georgian)
private val Sans = family(R.font.noto_sans_georgian)

private fun serif(size: Int) =
    TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = size.sp, lineHeight = (size * 1.3f).sp)

private fun sans(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Sans, fontWeight = weight, fontSize = size.sp, lineHeight = (size * 1.4f).sp)

// Spec scale: display 28 / title 20 / heading 17 in serif; body 15 / label 11 in sans.
val FandiaTypography = Typography(
    displayLarge = serif(28),
    displayMedium = serif(28),
    displaySmall = serif(28),
    headlineLarge = serif(28),
    headlineMedium = serif(20),
    headlineSmall = serif(20),
    titleLarge = serif(20),
    titleMedium = serif(17),
    titleSmall = serif(17),
    bodyLarge = sans(15),
    bodyMedium = sans(15),
    bodySmall = sans(15),
    labelLarge = sans(11, FontWeight.Medium),
    labelMedium = sans(11, FontWeight.Medium),
    labelSmall = sans(11, FontWeight.Medium),
)
