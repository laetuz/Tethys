package id.neotica.tethys.legacy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class BackupCodecTest {
    @Test
    public void roundTripPreservesLegacyFields() {
        LegacyState state = new LegacyState(12, 2, 55.5f, 72.25f, 64f, 1700000000000L, 0L);
        String code = BackupCodec.encode(state);
        assertTrue(code.startsWith("tethys1;f=12;t=2;hu=55.5;jo=72.25;en=64.0;b=1700000000000"));
        assertTrue(code.contains(";ow=;eq=;"));
        assertTrue(code.contains(";fd=0"));
        LegacyState decoded = BackupCodec.decode(code, 2000000000000L);
        assertNotNull(decoded);
        assertEquals(12, decoded.totalFishEaten);
        assertEquals(2, decoded.themeIndex);
        assertEquals(55.5f, decoded.hunger, 0.001f);
        assertEquals(72.25f, decoded.joy, 0.001f);
        assertEquals(64f, decoded.energy, 0.001f);
        assertEquals(1700000000000L, decoded.bornAtMillis);
        assertEquals(2000000000000L, decoded.savedAtMillis);
    }

    @Test
    public void decodesModernBackupAndMapsPremiumThemeToGreen() {
        String modern = "tethys1;f=43;t=4;hu=80;jo=70;en=60;b=1000;"
                + "ls=6;rb=7;bb=5;sb=6;db=24;pb=12;c=75;"
                + "ow=shell,crown,theme_ice;eq=shell,crown;"
                + "fs=pellets:12,flakes:5,krill:2,minnow:1,tuna:1,puffer:1;fd=12";
        LegacyState decoded = BackupCodec.decode(modern, 9000L);
        assertNotNull(decoded);
        assertEquals(43, decoded.totalFishEaten);
        assertEquals(LegacyRules.THEME_GREEN, decoded.themeIndex);
        assertEquals(80f, decoded.hunger, 0.001f);
        assertEquals(70f, decoded.joy, 0.001f);
        assertEquals(60f, decoded.energy, 0.001f);
        assertEquals(1000L, decoded.bornAtMillis);
        assertEquals(9000L, decoded.savedAtMillis);
        assertEquals(7, decoded.reefBest);
        assertEquals(5, decoded.bubbleBest);
        assertEquals(12, decoded.pearlBest);
    }

    @Test
    public void roundTripPreservesGameBests() {
        LegacyState state = new LegacyState(4, LegacyRules.THEME_CYAN,
                60f, 70f, 80f, 1700000000000L, 0L, 21, 34, 8);
        String code = BackupCodec.encode(state);
        assertTrue(code.contains(";rb=21;bb=34;sb=0;db=0;pb=8;"));
        LegacyState decoded = BackupCodec.decode(code, 2000000000000L);
        assertNotNull(decoded);
        assertEquals(21, decoded.reefBest);
        assertEquals(34, decoded.bubbleBest);
        assertEquals(8, decoded.pearlBest);
    }

    @Test
    public void clampsInvalidBestFields() {
        LegacyState decoded = BackupCodec.decode(
                "tethys1;f=5;t=0;hu=50;jo=50;en=80;b=0;rb=-3;bb=nope;pb=9", 1L);
        assertNotNull(decoded);
        assertEquals(0, decoded.reefBest);
        assertEquals(0, decoded.bubbleBest);
        assertEquals(9, decoded.pearlBest);
    }

    @Test
    public void decodesUnhatchedModernBackup() {
        LegacyState decoded = BackupCodec.decode(
                "tethys1;f=0;t=1;hu=70;jo=70;en=80;b=0", 9000L);
        assertNotNull(decoded);
        assertEquals(1, decoded.themeIndex);
        assertEquals(0L, decoded.bornAtMillis);
        assertEquals(0L, decoded.savedAtMillis);
    }

    @Test
    public void rejectsInvalidOrIncompleteCodes() {
        assertNull(BackupCodec.decode(null, 1L));
        assertNull(BackupCodec.decode("not-a-code", 1L));
        assertNull(BackupCodec.decode("tethys1;f=1;t=0;hu=50;jo=50", 1L));
        assertNull(BackupCodec.decode("tethys1;f=-1;t=0;hu=50;jo=50;en=80", 1L));
        assertNull(BackupCodec.decode("tethys1;f=x;t=0;hu=50;jo=50;en=80", 1L));
    }

    @Test
    public void clampsOutOfRangeValues() {
        LegacyState decoded = BackupCodec.decode(
                "tethys1;f=5;t=-7;hu=500;jo=-20;en=140;b=-3", 1L);
        assertNotNull(decoded);
        assertEquals(LegacyRules.THEME_GREEN, decoded.themeIndex);
        assertEquals(LegacyRules.NEED_MAX, decoded.hunger, 0.001f);
        assertEquals(0f, decoded.joy, 0.001f);
        assertEquals(LegacyRules.NEED_MAX, decoded.energy, 0.001f);
        assertEquals(0L, decoded.bornAtMillis);
    }

    @Test
    public void encodeAlwaysIncludesLegacyThemeInRange() {
        LegacyState state = new LegacyState(0, 99, 70f, 70f, 80f, 0L, 0L);
        String code = BackupCodec.encode(state);
        assertTrue(code.contains(";t=0;"));
        assertFalse(code.contains(";t=99;"));
    }
}
