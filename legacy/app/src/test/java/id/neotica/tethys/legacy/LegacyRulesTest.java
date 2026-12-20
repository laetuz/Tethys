package id.neotica.tethys.legacy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LegacyRulesTest {
    @Test
    public void moodThresholds() {
        assertEquals(LegacyRules.Mood.HAPPY, LegacyRules.resolveMood(70f, 70f));
        assertEquals(LegacyRules.Mood.HUNGRY, LegacyRules.resolveMood(30f, 100f));
        assertEquals(LegacyRules.Mood.BORED, LegacyRules.resolveMood(100f, 35f));
        assertEquals(LegacyRules.Mood.HUNGRY, LegacyRules.resolveMood(20f, 10f));
    }

    @Test
    public void offlineDecayAppliesAndFloorsAtTen() {
        long now = 300000000L;
        LegacyState state = new LegacyState(0, 0, 100f, 100f, 80f, 1000L, now - 120000L);
        LegacyRules.applyOfflineDecay(state, now);
        assertEquals(98f, state.hunger, 0.001f);
        assertEquals(99f, state.joy, 0.001f);
        assertEquals(now, state.savedAtMillis);
        state = new LegacyState(0, 0, 100f, 100f, 80f, 1000L, now - 48L * 60L * 60L * 1000L);
        LegacyRules.applyOfflineDecay(state, now);
        assertEquals(10f, state.hunger, 0.001f);
        assertEquals(10f, state.joy, 0.001f);
    }

    @Test
    public void veryOldSavesAlsoFloorAtTen() {
        long now = 300000000L;
        LegacyState state = new LegacyState(0, 0, 100f, 100f, 80f, 1000L, now - 30L * 60L * 60L * 1000L);
        LegacyRules.applyOfflineDecay(state, now);
        assertEquals(10f, state.hunger, 0.001f);
        assertEquals(10f, state.joy, 0.001f);
        assertEquals(now, state.savedAtMillis);
    }

    @Test
    public void unbornSharkDoesNotDecayOffline() {
        long now = 20000000L;
        LegacyState state = new LegacyState(0, 0, 70f, 70f, 80f, 0L, now - 3600000L);
        LegacyRules.applyOfflineDecay(state, now);
        assertEquals(70f, state.hunger, 0.001f);
        assertEquals(70f, state.joy, 0.001f);
        assertEquals(now - 3600000L, state.savedAtMillis);
    }

    @Test
    public void ageFormatting() {
        assertEquals("EGG", LegacyRules.formatAge(0L, 1000000L));
        assertEquals("45m", LegacyRules.formatAge(1000L, 1000L + 45L * 60000L));
        assertEquals("2h 5m", LegacyRules.formatAge(1000L, 1000L + 125L * 60000L));
        assertEquals("1d 3h", LegacyRules.formatAge(1000L, 1000L + 27L * 60L * 60L * 1000L));
    }

    @Test
    public void themeCyclesOnlyThroughFreePalettes() {
        assertEquals(1, LegacyRules.nextTheme(0));
        assertEquals(2, LegacyRules.nextTheme(1));
        assertEquals(0, LegacyRules.nextTheme(2));
        assertEquals("CYAN", LegacyRules.themeName(1));
    }
}
