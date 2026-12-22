package id.neotica.tethys.legacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class LegacyGame {
    static final int SPECIES_MINNOW = 0;
    static final int SPECIES_PUFFER = 1;
    static final int MINNOW_COUNT = 5;
    static final int PUFFER_COUNT = 1;
    static final float EGG_CENTER_Y_FRACTION = 0.68f;

    static final class Fish {
        int species;
        float x;
        float y;
        float targetX;
        float targetY;
        float targetTimer;
        float scareTimer;
        float respawnTimer;
        float phase;
        boolean alive;
        boolean facingRight;
    }

    final LegacyState state;
    private final Random random;
    final List<Fish> fish = new ArrayList<Fish>();

    float width;
    float height;
    float waterLeft;
    float waterRight;
    float waterTop;
    float waterBottom;

    float sharkX;
    float sharkY;
    float sharkTargetX;
    float sharkTargetY;
    float pelletX;
    float pelletY;
    boolean pelletActive;
    boolean hatched;
    boolean dragging;
    boolean facingRight;
    float petCooldown;
    float petFlash;
    float feedFlash;
    float time;

    private float wanderTimer;
    private boolean entitiesReady;

    LegacyGame(LegacyState state, Random random) {
        this.state = state;
        this.random = random;
        LegacyRules.normalize(this.state);
        hatched = this.state.bornAtMillis > 0L;
    }

    void setBounds(float width, float height) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        this.width = width;
        this.height = height;
        waterLeft = width * 0.05f;
        waterRight = width * 0.95f;
        waterTop = height * 0.16f;
        waterBottom = height * 0.84f;
        if (hatched) {
            if (!entitiesReady) {
                initWorld();
            } else {
                clampAll();
            }
        }
    }

    void applyOfflineDecay(long nowMillis) {
        if (hatched) {
            LegacyRules.applyOfflineDecay(state, nowMillis);
        }
    }

    LegacyRules.Mood getMood() {
        return LegacyRules.resolveMood(state.hunger, state.joy);
    }

    boolean hatch(long nowMillis) {
        if (hatched) {
            return false;
        }
        state.bornAtMillis = nowMillis;
        state.savedAtMillis = nowMillis;
        hatched = true;
        initWorld();
        return true;
    }

    void resetToEgg() {
        state.totalFishEaten = 0;
        state.themeIndex = LegacyRules.THEME_GREEN;
        state.hunger = 70f;
        state.joy = 70f;
        state.energy = 80f;
        state.bornAtMillis = 0L;
        state.savedAtMillis = 0L;
        state.reefBest = 0;
        state.bubbleBest = 0;
        state.pearlBest = 0;
        hatched = false;
        entitiesReady = false;
        dragging = false;
        pelletActive = false;
        petCooldown = 0f;
        petFlash = 0f;
        feedFlash = 0f;
        fish.clear();
        time = 0f;
    }

    void importState(LegacyState imported, long nowMillis) {
        state.totalFishEaten = imported.totalFishEaten;
        state.themeIndex = imported.themeIndex;
        state.hunger = imported.hunger;
        state.joy = imported.joy;
        state.energy = imported.energy;
        state.bornAtMillis = imported.bornAtMillis;
        state.savedAtMillis = imported.bornAtMillis > 0L ? nowMillis : 0L;
        state.reefBest = imported.reefBest;
        state.bubbleBest = imported.bubbleBest;
        state.pearlBest = imported.pearlBest;
        LegacyRules.normalize(state);
        hatched = state.bornAtMillis > 0L;
        entitiesReady = false;
        dragging = false;
        pelletActive = false;
        petCooldown = 0f;
        petFlash = 0f;
        feedFlash = 0f;
        fish.clear();
        time = 0f;
        if (hatched && width > 0f && height > 0f) {
            initWorld();
        }
    }

    boolean isOnShark(float x, float y) {
        if (!hatched) {
            return false;
        }
        return Math.abs(x - sharkX) <= width * 0.30f
                && Math.abs(y - sharkY) <= height * 0.08f;
    }

    boolean isOnEgg(float x, float y) {
        if (hatched) {
            return false;
        }
        float eggX = width * 0.5f;
        float eggY = height * EGG_CENTER_Y_FRACTION;
        return Math.abs(x - eggX) <= width * 0.22f
                && Math.abs(y - eggY) <= height * 0.13f;
    }

    boolean petShark() {
        if (!hatched || petCooldown > 0f) {
            return false;
        }
        state.joy = Math.min(LegacyRules.NEED_MAX, state.joy + LegacyRules.PET_JOY_GAIN);
        petCooldown = 0.35f;
        petFlash = 1.4f;
        return true;
    }

    void dropPellet(float x, float y) {
        if (!hatched) {
            return;
        }
        pelletX = clampX(x);
        pelletY = clampY(y);
        pelletActive = true;
    }

    boolean scareFishAt(float x, float y) {
        if (!hatched) {
            return false;
        }
        Fish nearest = null;
        float nearestDistance = Float.MAX_VALUE;
        float hitRadius = width * 0.12f;
        for (int i = 0; i < fish.size(); i++) {
            Fish f = fish.get(i);
            if (!f.alive) {
                continue;
            }
            float distance = distance(x, y, f.x, f.y);
            if (distance <= hitRadius && distance < nearestDistance) {
                nearest = f;
                nearestDistance = distance;
            }
        }
        if (nearest == null) {
            return false;
        }
        float dx = nearest.x - x;
        float dy = nearest.y - y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.01f) {
            dx = random.nextBoolean() ? 1f : -1f;
            dy = random.nextBoolean() ? 1f : -1f;
            length = (float) Math.sqrt(dx * dx + dy * dy);
        }
        nearest.targetX = clampX(nearest.x + dx / length * width * 0.55f);
        nearest.targetY = clampY(nearest.y + dy / length * height * 0.35f);
        nearest.scareTimer = 2.0f;
        nearest.targetTimer = 2.0f;
        return true;
    }

    void beginDrag() {
        if (!hatched) {
            return;
        }
        dragging = true;
        wanderTimer = 1.0f;
    }

    void dragSharkTo(float x, float y) {
        if (!dragging) {
            return;
        }
        float nextX = clampX(x);
        float nextY = clampY(y);
        if (nextX > sharkX + 0.5f) {
            facingRight = true;
        } else if (nextX < sharkX - 0.5f) {
            facingRight = false;
        }
        sharkX = nextX;
        sharkY = nextY;
    }

    void endDrag() {
        dragging = false;
        wanderTimer = 0.7f;
    }

    void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        if (dt > 0.25f) {
            dt = 0.25f;
        }
        time += dt;
        if (!hatched || width <= 0f || height <= 0f) {
            return;
        }
        if (!entitiesReady) {
            initWorld();
        }

        state.hunger = Math.max(
                LegacyRules.NEED_FLOOR,
                state.hunger - (dt / 60f) * LegacyRules.HUNGER_DECAY_PER_MIN
        );
        state.joy = Math.max(
                LegacyRules.NEED_FLOOR,
                state.joy - (dt / 60f) * LegacyRules.JOY_DECAY_PER_MIN
        );
        LegacyRules.normalize(state);

        if (petCooldown > 0f) {
            petCooldown = Math.max(0f, petCooldown - dt);
        }
        if (petFlash > 0f) {
            petFlash = Math.max(0f, petFlash - dt);
        }
        if (feedFlash > 0f) {
            feedFlash = Math.max(0f, feedFlash - dt);
        }

        updateFish(dt);
        updateShark(dt);
    }

    private void updateFish(float dt) {
        LegacyRules.Mood mood = getMood();
        for (int i = 0; i < fish.size(); i++) {
            Fish f = fish.get(i);
            if (!f.alive) {
                f.respawnTimer -= dt;
                if (f.respawnTimer <= 0f) {
                    spawnFish(f, f.species);
                }
                continue;
            }
            if (f.scareTimer > 0f) {
                f.scareTimer -= dt;
            }
            f.targetTimer -= dt;
            float dx = f.targetX - f.x;
            float dy = f.targetY - f.y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            if (f.targetTimer <= 0f || distance < width * 0.015f) {
                pickFishTarget(f);
                dx = f.targetX - f.x;
                dy = f.targetY - f.y;
            } else {
                float speed = f.species == SPECIES_MINNOW ? width * 0.17f : width * 0.085f;
                if (f.scareTimer > 0f) {
                    speed *= 2.1f;
                } else if (mood == LegacyRules.Mood.HUNGRY && f.species == SPECIES_MINNOW) {
                    speed *= 1.12f;
                }
                float step = speed * dt;
                if (distance > 0.001f) {
                    if (step >= distance) {
                        f.x = clampX(f.targetX);
                        f.y = clampY(f.targetY);
                    } else {
                        f.x = clampX(f.x + dx / distance * step);
                        f.y = clampY(f.y + dy / distance * step);
                    }
                    f.facingRight = dx >= 0f;
                }
            }
        }
    }

    private void updateShark(float dt) {
        if (dragging) {
            clampAll();
            return;
        }
        LegacyRules.Mood mood = getMood();
        float targetX;
        float targetY;
        float speed;
        boolean huntingFish = false;

        if (pelletActive) {
            targetX = pelletX;
            targetY = pelletY;
            speed = width * 0.24f;
        } else if (mood == LegacyRules.Mood.HUNGRY) {
            Fish prey = nearestMinnow();
            if (prey != null) {
                targetX = prey.x;
                targetY = prey.y;
                speed = width * 0.21f;
                huntingFish = true;
            } else {
                float[] wander = pickSharkWander(dt, mood);
                targetX = wander[0];
                targetY = wander[1];
                speed = wander[2];
            }
        } else {
            float[] wander = pickSharkWander(dt, mood);
            targetX = wander[0];
            targetY = wander[1];
            speed = wander[2];
        }

        float dx = targetX - sharkX;
        float dy = targetY - sharkY;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance > 0.001f) {
            float step = speed * dt;
            if (step >= distance) {
                sharkX = clampX(targetX);
                sharkY = clampY(targetY);
            } else {
                sharkX = clampX(sharkX + dx / distance * step);
                sharkY = clampY(sharkY + dy / distance * step);
            }
            if (Math.abs(dx) > 0.2f) {
                facingRight = dx > 0f;
            }
        }

        float eatRadius = width * 0.075f;
        if (pelletActive && distance(sharkX, sharkY, pelletX, pelletY) <= eatRadius) {
            pelletActive = false;
            state.hunger = Math.min(LegacyRules.NEED_MAX,
                    state.hunger + LegacyRules.PELLET_HUNGER_GAIN);
            state.joy = Math.min(LegacyRules.NEED_MAX,
                    state.joy + LegacyRules.PELLET_JOY_GAIN);
            feedFlash = 1.0f;
            wanderTimer = 0f;
        } else if (!pelletActive && huntingFish) {
            Fish prey = nearestMinnow();
            if (prey != null && distance(sharkX, sharkY, prey.x, prey.y) <= eatRadius) {
                prey.alive = false;
                prey.respawnTimer = 12f + random.nextFloat() * 8f;
                state.totalFishEaten++;
                state.hunger = Math.min(LegacyRules.NEED_MAX,
                        state.hunger + LegacyRules.FISH_HUNGER_GAIN);
                state.joy = Math.min(LegacyRules.NEED_MAX,
                        state.joy + LegacyRules.FISH_JOY_GAIN);
                feedFlash = 1.0f;
                wanderTimer = 0f;
            }
        }
    }

    private float[] pickSharkWander(float dt, LegacyRules.Mood mood) {
        wanderTimer -= dt;
        float distance = distance(sharkX, sharkY, sharkTargetX, sharkTargetY);
        if (wanderTimer <= 0f || distance < width * 0.02f) {
            sharkTargetX = waterLeft + width * 0.08f
                    + random.nextFloat() * (waterRight - waterLeft - width * 0.16f);
            sharkTargetY = waterTop + height * 0.05f
                    + random.nextFloat() * (waterBottom - waterTop - height * 0.10f);
            wanderTimer = 2.2f + random.nextFloat() * 2.8f;
        }
        float speed = mood == LegacyRules.Mood.BORED ? width * 0.075f : width * 0.14f;
        return new float[] {sharkTargetX, sharkTargetY, speed};
    }

    private void initWorld() {
        if (width <= 0f || height <= 0f || !hatched) {
            return;
        }
        sharkX = width * 0.5f;
        sharkY = (waterTop + waterBottom) * 0.5f;
        sharkTargetX = sharkX;
        sharkTargetY = sharkY;
        wanderTimer = 0f;
        facingRight = false;
        dragging = false;
        pelletActive = false;
        fish.clear();
        for (int i = 0; i < MINNOW_COUNT; i++) {
            Fish minnow = new Fish();
            minnow.species = SPECIES_MINNOW;
            spawnFish(minnow, SPECIES_MINNOW);
            fish.add(minnow);
        }
        for (int i = 0; i < PUFFER_COUNT; i++) {
            Fish puffer = new Fish();
            puffer.species = SPECIES_PUFFER;
            spawnFish(puffer, SPECIES_PUFFER);
            fish.add(puffer);
        }
        entitiesReady = true;
        clampAll();
    }

    private void spawnFish(Fish fish, int species) {
        fish.species = species;
        fish.alive = true;
        fish.x = randomX();
        fish.y = randomY();
        fish.scareTimer = 0f;
        fish.respawnTimer = 0f;
        fish.phase = random.nextFloat() * 6.2832f;
        fish.facingRight = random.nextBoolean();
        pickFishTarget(fish);
    }

    private void pickFishTarget(Fish fish) {
        fish.targetX = randomX();
        fish.targetY = randomY();
        fish.targetTimer = 2.0f + random.nextFloat() * 3.5f;
    }

    private Fish nearestMinnow() {
        Fish best = null;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i < fish.size(); i++) {
            Fish f = fish.get(i);
            if (!f.alive || f.species != SPECIES_MINNOW) {
                continue;
            }
            float d = distance(sharkX, sharkY, f.x, f.y);
            if (d < bestDistance) {
                bestDistance = d;
                best = f;
            }
        }
        return best;
    }

    private void clampAll() {
        if (width <= 0f || height <= 0f) {
            return;
        }
        sharkX = clampX(sharkX);
        sharkY = clampY(sharkY);
        sharkTargetX = clampX(sharkTargetX);
        sharkTargetY = clampY(sharkTargetY);
        if (pelletActive) {
            pelletX = clampX(pelletX);
            pelletY = clampY(pelletY);
        }
        for (int i = 0; i < fish.size(); i++) {
            Fish f = fish.get(i);
            f.x = clampX(f.x);
            f.y = clampY(f.y);
            f.targetX = clampX(f.targetX);
            f.targetY = clampY(f.targetY);
        }
    }

    private float randomX() {
        return waterLeft + width * 0.08f
                + random.nextFloat() * (waterRight - waterLeft - width * 0.16f);
    }

    private float randomY() {
        return waterTop + height * 0.05f
                + random.nextFloat() * (waterBottom - waterTop - height * 0.10f);
    }

    private float clampX(float x) {
        return Math.max(waterLeft, Math.min(waterRight, x));
    }

    private float clampY(float y) {
        return Math.max(waterTop, Math.min(waterBottom, y));
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
