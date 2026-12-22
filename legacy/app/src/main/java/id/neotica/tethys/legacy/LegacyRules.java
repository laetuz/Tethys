package id.neotica.tethys.legacy;

final class LegacyRules {
    static final float NEED_MAX = 100f;
    static final float NEED_FLOOR = 10f;
    static final float HUNGER_DECAY_PER_MIN = 1.0f;
    static final float JOY_DECAY_PER_MIN = 0.5f;
    static final long OFFLINE_DECAY_CAP_MS = 12L * 60L * 60L * 1000L;

    static final float HUNGRY_ENTER = 30f;
    static final float BORED_ENTER = 35f;

    static final float FISH_HUNGER_GAIN = 12f;
    static final float FISH_JOY_GAIN = 5f;
    static final float PELLET_HUNGER_GAIN = 18f;
    static final float PELLET_JOY_GAIN = 2f;
    static final float PET_JOY_GAIN = 6f;

    static final int THEME_GREEN = 0;
    static final int THEME_CYAN = 1;
    static final int THEME_AMBER = 2;
    static final int THEME_COUNT = 3;

    enum Mood {
        HAPPY,
        HUNGRY,
        BORED
    }

    private LegacyRules() {
    }

    static float clamp(float value, float min, float max) {
        if (Float.isNaN(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    static LegacyState freshState() {
        return new LegacyState(0, THEME_GREEN, 70f, 70f, 80f, 0L, 0L);
    }

    static void normalize(LegacyState state) {
        if (state.totalFishEaten < 0) {
            state.totalFishEaten = 0;
        }
        int theme = state.themeIndex % THEME_COUNT;
        if (theme < 0) {
            theme += THEME_COUNT;
        }
        state.themeIndex = theme;
        state.hunger = clamp(state.hunger, 0f, NEED_MAX);
        state.joy = clamp(state.joy, 0f, NEED_MAX);
        state.energy = clamp(state.energy, 0f, NEED_MAX);
        if (state.bornAtMillis < 0L) {
            state.bornAtMillis = 0L;
        }
        if (state.savedAtMillis < 0L) {
            state.savedAtMillis = 0L;
        }
        if (state.reefBest < 0) {
            state.reefBest = 0;
        }
        if (state.bubbleBest < 0) {
            state.bubbleBest = 0;
        }
        if (state.pearlBest < 0) {
            state.pearlBest = 0;
        }
    }

    static void applyOfflineDecay(LegacyState state, long nowMillis) {
        if (state.bornAtMillis <= 0L || state.savedAtMillis <= 0L) {
            return;
        }
        long elapsed = Math.max(0L, Math.min(OFFLINE_DECAY_CAP_MS, nowMillis - state.savedAtMillis));
        float minutes = elapsed / 60000f;
        state.hunger = Math.max(NEED_FLOOR, state.hunger - minutes * HUNGER_DECAY_PER_MIN);
        state.joy = Math.max(NEED_FLOOR, state.joy - minutes * JOY_DECAY_PER_MIN);
        normalize(state);
        state.savedAtMillis = nowMillis;
    }

    static Mood resolveMood(float hunger, float joy) {
        if (hunger <= HUNGRY_ENTER) {
            return Mood.HUNGRY;
        }
        if (joy <= BORED_ENTER) {
            return Mood.BORED;
        }
        return Mood.HAPPY;
    }

    static String moodName(Mood mood) {
        switch (mood) {
            case HUNGRY:
                return "HUNGRY";
            case BORED:
                return "BORED";
            default:
                return "HAPPY";
        }
    }

    static String moodPhrase(Mood mood, float hunger, float joy) {
        switch (mood) {
            case HUNGRY:
                return hunger <= 15f ? "snapping at the water" : "hoping something swims by";
            case BORED:
                return "knocking on the glass";
            default:
                return "drifting with the current";
        }
    }

    static int nextTheme(int themeIndex) {
        return (themeIndex + 1) % THEME_COUNT;
    }

    static String themeName(int themeIndex) {
        switch (((themeIndex % THEME_COUNT) + THEME_COUNT) % THEME_COUNT) {
            case THEME_CYAN:
                return "CYAN";
            case THEME_AMBER:
                return "AMBER";
            default:
                return "GREEN";
        }
    }

    static String formatAge(long bornAtMillis, long nowMillis) {
        if (bornAtMillis <= 0L) {
            return "EGG";
        }
        long totalMinutes = Math.max(0L, (nowMillis - bornAtMillis) / 60000L);
        if (totalMinutes < 60L) {
            return totalMinutes + "m";
        }
        if (totalMinutes < 24L * 60L) {
            return (totalMinutes / 60L) + "h " + (totalMinutes % 60L) + "m";
        }
        return (totalMinutes / (24L * 60L)) + "d " + ((totalMinutes % (24L * 60L)) / 60L) + "h";
    }
}
