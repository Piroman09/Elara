package com.piroman.elara.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.piroman.elara.R

/** Inter, bundled at five static weights — the app's only typeface. */
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

/** The Elara type scale (spec §3.3), all Inter. */
@Immutable
data class ElaraTypography(
    val display: TextStyle,
    val heroName: TextStyle,
    val detailTitle: TextStyle,
    val sectionTitle: TextStyle,
    val menuLabel: TextStyle,
    val action: TextStyle,
    val rowTitle: TextStyle,
    val rowSubtitle: TextStyle,
    val body: TextStyle,
    val miniTitle: TextStyle,
    val overline: TextStyle,
    val cardTitle: TextStyle,
    val cardMeta: TextStyle,
    val tileTitle: TextStyle,
    val albumOverline: TextStyle,
    val albumTitle: TextStyle,
    val pillSmall: TextStyle,
    val navLabel: TextStyle,
    val playerTitle: TextStyle,
    val playerArtist: TextStyle,
    val playerTime: TextStyle,
    val playerUtility: TextStyle,
    val queueHeaderTitle: TextStyle,
    val queueHeaderArtist: TextStyle,
    val progressLabel: TextStyle,
    val sheetTitle: TextStyle,
    val lyricActive: TextStyle,
    val lyricInactive: TextStyle
)

private fun elaraStyle(
    weight: FontWeight,
    size: Float,
    lineHeight: Float,
    letterSpacing: Float = 0f,
    features: String? = null
): TextStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    fontFeatureSettings = features
)

val ElaraType = ElaraTypography(
    display = elaraStyle(FontWeight.Bold, 33f, 40f, -0.4f),
    heroName = elaraStyle(FontWeight.Bold, 34f, 40f, -0.4f),
    detailTitle = elaraStyle(FontWeight.Bold, 28f, 34f, -0.3f),
    sectionTitle = elaraStyle(FontWeight.Bold, 20f, 26f, -0.2f),
    menuLabel = elaraStyle(FontWeight.Normal, 19f, 26f, -0.1f),
    action = elaraStyle(FontWeight.SemiBold, 15f, 20f),
    rowTitle = elaraStyle(FontWeight.Medium, 15f, 20f, -0.1f),
    rowSubtitle = elaraStyle(FontWeight.Normal, 13f, 18f),
    body = elaraStyle(FontWeight.Normal, 15f, 22f),
    miniTitle = elaraStyle(FontWeight.SemiBold, 16f, 20f),
    overline = elaraStyle(FontWeight.Normal, 14f, 18f),
    cardTitle = elaraStyle(FontWeight.SemiBold, 14f, 18f),
    cardMeta = elaraStyle(FontWeight.Normal, 13f, 17f),
    tileTitle = elaraStyle(FontWeight.Medium, 14f, 18f),
    albumOverline = elaraStyle(FontWeight.SemiBold, 11f, 14f, 0.6f),
    albumTitle = elaraStyle(FontWeight.Bold, 18f, 24f, -0.2f),
    pillSmall = elaraStyle(FontWeight.SemiBold, 13f, 16f),
    navLabel = elaraStyle(FontWeight.Medium, 10.5f, 14f),
    playerTitle = elaraStyle(FontWeight.Bold, 23f, 29f, -0.3f),
    playerArtist = elaraStyle(FontWeight.Normal, 19f, 25f),
    playerTime = elaraStyle(FontWeight.Normal, 13f, 18f, features = "tnum"),
    playerUtility = elaraStyle(FontWeight.SemiBold, 15f, 20f),
    queueHeaderTitle = elaraStyle(FontWeight.Bold, 18f, 24f),
    queueHeaderArtist = elaraStyle(FontWeight.Normal, 15f, 20f),
    progressLabel = elaraStyle(FontWeight.SemiBold, 11f, 14f, features = "tnum"),
    sheetTitle = elaraStyle(FontWeight.Bold, 20f, 26f),
    lyricActive = elaraStyle(FontWeight.Bold, 22f, 32f),
    lyricInactive = elaraStyle(FontWeight.SemiBold, 20f, 30f)
)
