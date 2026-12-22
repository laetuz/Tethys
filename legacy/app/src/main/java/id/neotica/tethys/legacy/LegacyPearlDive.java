package id.neotica.tethys.legacy;

import java.util.Random;

final class LegacyPearlDive {
    static final int PHASE_READY = 0;
    static final int PHASE_PLAYING = 1;
    static final int PHASE_DONE = 2;

    static final int MAX_LIVES = 3;
    static final float START_SPEED = 0.55f;
    static final float MAX_SPEED = 1.6f;
    static final float START_ZONE = 0.28f;
    static final float MIN_ZONE = 0.10f;
    static final float RESOLVE_PAUSE = 0.35f;

    private final Random random;

    private int phase = PHASE_READY;
    private float marker;
    private float direction = 1f;
    private float speed = START_SPEED;
    private float zoneCenter = 0.5f;
    private float zoneWidth = START_ZONE;
    private int pearls;
    private int lives = MAX_LIVES;
    private int perfects;
    private float pause;
    private float flash;
    private String message = "";
    private float time;

    LegacyPearlDive(Random random) {
        this.random = random;
    }

    void start() {
        if (phase == PHASE_READY) {
            freshRun();
        }
    }

    void restart() {
        freshRun();
    }

    private void freshRun() {
        phase = PHASE_PLAYING;
        marker = 0f;
        direction = 1f;
        speed = START_SPEED;
        zoneCenter = 0.15f + random.nextFloat() * 0.70f;
        zoneWidth = START_ZONE;
        pearls = 0;
        lives = MAX_LIVES;
        perfects = 0;
        pause = 0f;
        flash = 0f;
        message = "";
        time = 0f;
    }

    void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        if (dt > 0.25f) {
            dt = 0.25f;
        }
        if (phase != PHASE_PLAYING) {
            time += dt;
            return;
        }
        pause = Math.max(0f, pause - dt);
        if (pause <= 0f) {
            marker += direction * speed * dt;
            if (marker < 0f) {
                marker = -marker;
                direction = 1f;
            }
            if (marker > 1f) {
                marker = 2f - marker;
                direction = -1f;
            }
        }
        marker = Math.max(0f, Math.min(1f, marker));
        flash = Math.max(0f, flash - dt);
        time += dt;
    }

    void tap() {
        if (phase == PHASE_READY) {
            freshRun();
            return;
        }
        if (phase != PHASE_PLAYING) {
            return;
        }
        float half = zoneWidth * 0.5f;
        float distance = Math.abs(marker - zoneCenter);
        if (distance <= half) {
            boolean perfect = distance <= half / 3f;
            int gain = perfect ? 2 : 1;
            pearls += gain;
            if (perfect) {
                perfects++;
            }
            speed = Math.min(MAX_SPEED, speed + 0.05f);
            zoneWidth = Math.max(MIN_ZONE, zoneWidth - 0.012f);
            zoneCenter = 0.15f + random.nextFloat() * 0.70f;
            pause = RESOLVE_PAUSE;
            flash = 0.25f;
            message = perfect ? "PERFECT +2" : "PEARL +1";
        } else {
            lives--;
            flash = 0.3f;
            message = "MISS";
            if (lives <= 0) {
                phase = PHASE_DONE;
            }
        }
    }

    int getPhase() {
        return phase;
    }

    float getMarker() {
        return marker;
    }

    float getDirection() {
        return direction;
    }

    float getSpeed() {
        return speed;
    }

    float getZoneCenter() {
        return zoneCenter;
    }

    float getZoneWidth() {
        return zoneWidth;
    }

    int getPearls() {
        return pearls;
    }

    int getLives() {
        return lives;
    }

    int getPerfects() {
        return perfects;
    }

    float getPause() {
        return pause;
    }

    float getFlash() {
        return flash;
    }

    String getMessage() {
        return message;
    }

    float getTime() {
        return time;
    }
}
