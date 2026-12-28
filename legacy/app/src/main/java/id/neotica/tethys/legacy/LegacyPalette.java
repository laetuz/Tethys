package id.neotica.tethys.legacy;

final class LegacyPalette {
    final int shark;
    final int minnow;
    final int puffer;
    final int food;
    final int bubble;
    final int plant;
    final int ground;

    private LegacyPalette(int shark, int minnow, int puffer, int food,
                          int bubble, int plant, int ground) {
        this.shark = shark;
        this.minnow = minnow;
        this.puffer = puffer;
        this.food = food;
        this.bubble = bubble;
        this.plant = plant;
        this.ground = ground;
    }

    static LegacyPalette forTheme(int themeIndex) {
        switch (themeIndex) {
            case LegacyRules.THEME_CYAN:
                return new LegacyPalette(0xFF00E5FF, 0xFF00E5FF, 0xFFB2EBF2,
                        0xFFB2EBF2, 0xFF00838F, 0xFF26C6DA, 0xFF074B57);
            case LegacyRules.THEME_AMBER:
                return new LegacyPalette(0xFFFFB300, 0xFFFFC107, 0xFFFFE082,
                        0xFFFFE082, 0xFF8D6E63, 0xFFFFA000, 0xFF543800);
            default:
                return new LegacyPalette(0xFF00FF41, 0xFF00FF41, 0xFFC6FF00,
                        0xFFB6FF7A, 0xFF00A32A, 0xFF00C853, 0xFF0C5220);
        }
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
