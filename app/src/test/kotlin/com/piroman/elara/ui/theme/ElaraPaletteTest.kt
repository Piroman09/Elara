package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class ElaraPaletteTest {

    @Test
    fun lightPalettePinsMeasuredTokens() {
        val p = LightElaraPalette
        assertEquals(Color(0xFFFFFFFF), p.bg)
        assertEquals(Color(0xFFF7F7F9), p.chrome)
        assertEquals(Color(0xFFFFFFFF), p.surface)
        assertEquals(Color(0xFFEFEFF2), p.pillFill)
        assertEquals(Color(0xFF0B0B0F), p.textPrimary)
        assertEquals(Color(0xFF6B6B73), p.textSecondary)
        assertEquals(Color(0xFF9A9AA2), p.chevron)
        assertEquals(Color(0xFF5B3DF5), p.accent)
        assertEquals(Color(0xFFFFFFFF), p.onAccent)
        assertEquals(Color(0xFFECE7FE), p.accentSoft)
        assertEquals(Color(0xFFE4E4E8), p.divider)
        assertEquals(Color(0xFFD92D20), p.error)
        assertEquals(Color(0xFF15803D), p.success)
        assertEquals(Color(0xFFB45309), p.warning)
        assertEquals(Color(0x52000000), p.scrim)
        assertEquals(Color(0x1A000000), p.shadow)
        assertEquals(p.accent, p.progress)
        assertEquals(0.38f, p.textDisabled.alpha, 0.001f)
    }

    @Test
    fun darkPalettePinsMeasuredTokens() {
        val p = DarkElaraPalette
        assertEquals(Color(0xFF000000), p.bg)
        assertEquals(Color(0xFF161618), p.chrome)
        assertEquals(Color(0xFF1C1C1F), p.surface)
        assertEquals(Color(0xFF222226), p.pillFill)
        assertEquals(Color(0xFFF5F5F7), p.textPrimary)
        assertEquals(Color(0xFF9D9DA6), p.textSecondary)
        assertEquals(Color(0xFF9A9AA2), p.chevron)
        assertEquals(Color(0xFF9B87FF), p.accent)
        assertEquals(Color(0xFFFFFFFF), p.onAccent)
        assertEquals(Color(0xFF2B2545), p.accentSoft)
        assertEquals(Color(0xFF2C2C30), p.divider)
        assertEquals(Color(0xFFFF6B6B), p.error)
        assertEquals(Color(0xFF4ADE80), p.success)
        assertEquals(Color(0xFFFBBF24), p.warning)
        assertEquals(Color(0x7A000000), p.scrim)
        assertEquals(Color(0x8C000000), p.shadow)
    }

    @Test
    fun typeScalePinsMockupSizes() {
        assertEquals(33.sp, ElaraType.display.fontSize)
        assertEquals(40.sp, ElaraType.display.lineHeight)
        assertEquals(FontWeight.Bold, ElaraType.display.fontWeight)
        assertEquals((-0.4).sp, ElaraType.display.letterSpacing)
        assertEquals(34.sp, ElaraType.heroName.fontSize)
        assertEquals(28.sp, ElaraType.detailTitle.fontSize)
        assertEquals(20.sp, ElaraType.sectionTitle.fontSize)
        assertEquals(19.sp, ElaraType.menuLabel.fontSize)
        assertEquals(15.sp, ElaraType.action.fontSize)
        assertEquals(15.sp, ElaraType.rowTitle.fontSize)
        assertEquals(13.sp, ElaraType.rowSubtitle.fontSize)
        assertEquals(15.sp, ElaraType.body.fontSize)
        assertEquals(16.sp, ElaraType.miniTitle.fontSize)
        assertEquals(14.sp, ElaraType.overline.fontSize)
        assertEquals(14.sp, ElaraType.cardTitle.fontSize)
        assertEquals(13.sp, ElaraType.cardMeta.fontSize)
        assertEquals(14.sp, ElaraType.tileTitle.fontSize)
        assertEquals(11.sp, ElaraType.albumOverline.fontSize)
        assertEquals(18.sp, ElaraType.albumTitle.fontSize)
        assertEquals(13.sp, ElaraType.pillSmall.fontSize)
        assertEquals(10.5.sp, ElaraType.navLabel.fontSize)
        assertEquals(23.sp, ElaraType.playerTitle.fontSize)
        assertEquals(19.sp, ElaraType.playerArtist.fontSize)
        assertEquals(13.sp, ElaraType.playerTime.fontSize)
        assertEquals(15.sp, ElaraType.playerUtility.fontSize)
        assertEquals(18.sp, ElaraType.queueHeaderTitle.fontSize)
        assertEquals(15.sp, ElaraType.queueHeaderArtist.fontSize)
        assertEquals(11.sp, ElaraType.progressLabel.fontSize)
        assertEquals(20.sp, ElaraType.sheetTitle.fontSize)
        assertEquals(22.sp, ElaraType.lyricActive.fontSize)
        assertEquals(20.sp, ElaraType.lyricInactive.fontSize)
    }
}
