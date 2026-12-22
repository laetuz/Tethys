package id.neotica.tethys.legacy;

final class LegacyState {
    int totalFishEaten;
    int themeIndex;
    float hunger;
    float joy;
    float energy;
    long bornAtMillis;
    long savedAtMillis;
    int reefBest;
    int bubbleBest;
    int pearlBest;

    LegacyState() {
    }

    LegacyState(int totalFishEaten, int themeIndex, float hunger, float joy, float energy,
                long bornAtMillis, long savedAtMillis) {
        this(totalFishEaten, themeIndex, hunger, joy, energy, bornAtMillis, savedAtMillis,
                0, 0, 0);
    }

    LegacyState(int totalFishEaten, int themeIndex, float hunger, float joy, float energy,
                long bornAtMillis, long savedAtMillis,
                int reefBest, int bubbleBest, int pearlBest) {
        this.totalFishEaten = totalFishEaten;
        this.themeIndex = themeIndex;
        this.hunger = hunger;
        this.joy = joy;
        this.energy = energy;
        this.bornAtMillis = bornAtMillis;
        this.savedAtMillis = savedAtMillis;
        this.reefBest = reefBest;
        this.bubbleBest = bubbleBest;
        this.pearlBest = pearlBest;
    }

    LegacyState copy() {
        return new LegacyState(totalFishEaten, themeIndex, hunger, joy, energy,
                bornAtMillis, savedAtMillis, reefBest, bubbleBest, pearlBest);
    }
}
