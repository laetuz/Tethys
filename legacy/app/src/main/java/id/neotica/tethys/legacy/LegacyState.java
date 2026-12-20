package id.neotica.tethys.legacy;

final class LegacyState {
    int totalFishEaten;
    int themeIndex;
    float hunger;
    float joy;
    float energy;
    long bornAtMillis;
    long savedAtMillis;

    LegacyState() {
    }

    LegacyState(int totalFishEaten, int themeIndex, float hunger, float joy, float energy,
                long bornAtMillis, long savedAtMillis) {
        this.totalFishEaten = totalFishEaten;
        this.themeIndex = themeIndex;
        this.hunger = hunger;
        this.joy = joy;
        this.energy = energy;
        this.bornAtMillis = bornAtMillis;
        this.savedAtMillis = savedAtMillis;
    }

    LegacyState copy() {
        return new LegacyState(totalFishEaten, themeIndex, hunger, joy, energy,
                bornAtMillis, savedAtMillis);
    }
}
