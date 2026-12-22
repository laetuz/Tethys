package id.neotica.tethys.legacy;

import java.util.HashMap;
import java.util.Map;

final class BackupCodec {
    static final String PREFIX = "tethys1";

    private BackupCodec() {
    }

    static LegacyState decode(String code, long nowMillis) {
        if (code == null) {
            return null;
        }
        String trimmed = code.trim();
        if (!trimmed.startsWith(PREFIX + ";")) {
            return null;
        }
        String[] parts = trimmed.substring(PREFIX.length() + 1).split(";");
        Map<String, String> fields = new HashMap<String, String>();
        for (String part : parts) {
            int index = part.indexOf('=');
            if (index > 0) {
                fields.put(part.substring(0, index), part.substring(index + 1));
            }
        }
        try {
            String fishValue = fields.get("f");
            String themeValue = fields.get("t");
            String hungerValue = fields.get("hu");
            String joyValue = fields.get("jo");
            String energyValue = fields.get("en");
            if (fishValue == null || themeValue == null || hungerValue == null
                    || joyValue == null || energyValue == null) {
                return null;
            }
            int fish = Integer.parseInt(fishValue);
            int theme = Integer.parseInt(themeValue);
            float hunger = Float.parseFloat(hungerValue);
            float joy = Float.parseFloat(joyValue);
            float energy = Float.parseFloat(energyValue);
            if (fish < 0 || Float.isNaN(hunger) || Float.isNaN(joy) || Float.isNaN(energy)) {
                return null;
            }
            long born = 0L;
            String bornValue = fields.get("b");
            if (bornValue != null) {
                born = Math.max(0L, Long.parseLong(bornValue));
            }
            int normalizedTheme = ((theme % 6) + 6) % 6;
            int legacyTheme = normalizedTheme < LegacyRules.THEME_COUNT
                    ? normalizedTheme : LegacyRules.THEME_GREEN;
            LegacyState state = new LegacyState(
                    fish,
                    legacyTheme,
                    LegacyRules.clamp(hunger, 0f, LegacyRules.NEED_MAX),
                    LegacyRules.clamp(joy, 0f, LegacyRules.NEED_MAX),
                    LegacyRules.clamp(energy, 0f, LegacyRules.NEED_MAX),
                    born,
                    born > 0L ? nowMillis : 0L,
                    parseBest(fields.get("rb")),
                    parseBest(fields.get("bb")),
                    parseBest(fields.get("pb"))
            );
            return state;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int parseBest(String value) {
        if (value == null) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    static String encode(LegacyState state) {
        LegacyState safe = state.copy();
        LegacyRules.normalize(safe);
        StringBuilder out = new StringBuilder();
        out.append(PREFIX);
        out.append(";f=").append(safe.totalFishEaten);
        out.append(";t=").append(safe.themeIndex);
        out.append(";hu=").append(Float.toString(safe.hunger));
        out.append(";jo=").append(Float.toString(safe.joy));
        out.append(";en=").append(Float.toString(safe.energy));
        out.append(";b=").append(Math.max(0L, safe.bornAtMillis));
        out.append(";ls=0");
        out.append(";rb=").append(safe.reefBest);
        out.append(";bb=").append(safe.bubbleBest);
        out.append(";sb=0");
        out.append(";db=0");
        out.append(";pb=").append(safe.pearlBest);
        out.append(";c=0");
        out.append(";ow=");
        out.append(";eq=");
        out.append(";fs=pellets:0,flakes:0,krill:0,minnow:0,tuna:0,puffer:0");
        out.append(";fd=0");
        return out.toString();
    }
}
