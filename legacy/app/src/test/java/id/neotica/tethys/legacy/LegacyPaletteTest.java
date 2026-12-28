package id.neotica.tethys.legacy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LegacyPaletteTest {
    @Test
    public void mapsThemesToExpectedColors() {
        LegacyPalette green = LegacyPalette.forTheme(LegacyRules.THEME_GREEN);
        LegacyPalette cyan = LegacyPalette.forTheme(LegacyRules.THEME_CYAN);
        LegacyPalette amber = LegacyPalette.forTheme(LegacyRules.THEME_AMBER);
        assertEquals(0xFF00FF41, green.shark);
        assertEquals(0xFF00E5FF, cyan.shark);
        assertEquals(0xFFFFB300, amber.shark);
        assertEquals(0xFF0C5220, green.ground);
        assertEquals(0xFF074B57, cyan.ground);
        assertEquals(0xFF543800, amber.ground);
    }

    @Test
    public void unknownThemeFallsBackToGreen() {
        LegacyPalette palette = LegacyPalette.forTheme(99);
        assertEquals(0xFF00FF41, palette.shark);
        assertEquals(0xFF00FF41, palette.minnow);
    }

    @Test
    public void withAlphaKeepsRgbAndSetsAlpha() {
        assertEquals(0x80FF00FF, LegacyPalette.withAlpha(0xFF00FF, 0x80));
    }
}
