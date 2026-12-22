package id.neotica.tethys.legacy;

import android.content.Context;
import android.content.SharedPreferences;

final class LegacyStore {
    private static final String PREFS_NAME = "tethys_legacy";
    private static final String KEY_FISH = "total_fish_eaten";
    private static final String KEY_THEME = "theme_index";
    private static final String KEY_HUNGER = "hunger";
    private static final String KEY_JOY = "joy";
    private static final String KEY_ENERGY = "energy";
    private static final String KEY_BORN = "born_at_millis";
    private static final String KEY_SAVED = "saved_at_millis";
    private static final String KEY_REEF_BEST = "reef_best";
    private static final String KEY_BUBBLE_BEST = "bubble_best";
    private static final String KEY_PEARL_BEST = "pearl_best";

    private final SharedPreferences prefs;

    LegacyStore(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    LegacyState load() {
        LegacyState state = new LegacyState(
                prefs.getInt(KEY_FISH, 0),
                prefs.getInt(KEY_THEME, LegacyRules.THEME_GREEN),
                prefs.getFloat(KEY_HUNGER, 70f),
                prefs.getFloat(KEY_JOY, 70f),
                prefs.getFloat(KEY_ENERGY, 80f),
                prefs.getLong(KEY_BORN, 0L),
                prefs.getLong(KEY_SAVED, 0L),
                prefs.getInt(KEY_REEF_BEST, 0),
                prefs.getInt(KEY_BUBBLE_BEST, 0),
                prefs.getInt(KEY_PEARL_BEST, 0)
        );
        LegacyRules.normalize(state);
        return state;
    }

    void save(LegacyState state) {
        LegacyState safe = state.copy();
        LegacyRules.normalize(safe);
        prefs.edit()
                .putInt(KEY_FISH, safe.totalFishEaten)
                .putInt(KEY_THEME, safe.themeIndex)
                .putFloat(KEY_HUNGER, safe.hunger)
                .putFloat(KEY_JOY, safe.joy)
                .putFloat(KEY_ENERGY, safe.energy)
                .putLong(KEY_BORN, safe.bornAtMillis)
                .putLong(KEY_SAVED, safe.savedAtMillis)
                .putInt(KEY_REEF_BEST, safe.reefBest)
                .putInt(KEY_BUBBLE_BEST, safe.bubbleBest)
                .putInt(KEY_PEARL_BEST, safe.pearlBest)
                .commit();
    }
}
