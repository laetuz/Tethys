package id.neotica.tethys.legacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class LegacyBubblePopper {
    static final int PHASE_READY = 0;
    static final int PHASE_PLAYING = 1;
    static final int PHASE_DONE = 2;

    static final float POPPER_SECONDS = 45f;
    static final float LURE_RADIUS = 36f;
    static final float SMALL_RADIUS = 34f;
    static final float MEDIUM_RADIUS = 40f;
    static final float LARGE_RADIUS = 52f;

    static final class Bubble {
        float x;
        float y;
        float radius;
        float speed;
        float drift;
        float phase;
        int points;
        boolean lure;
    }

    private final Random random;
    private final List<Bubble> bubbles = new ArrayList<Bubble>();

    private float width;
    private float height;
    private float radiusScale = 1f;
    private int phase = PHASE_READY;
    private int scoreInt;
    private int combo = 1;
    private float timeLeft = POPPER_SECONDS;
    private float time;
    private float spawnAccum;

    LegacyBubblePopper(Random random) {
        this.random = random;
    }

    void setBounds(float width, float height, float radiusScale) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        this.width = width;
        this.height = height;
        this.radiusScale = Math.max(0.5f, radiusScale);
        reset(PHASE_READY);
    }

    void start() {
        if (phase == PHASE_READY) {
            reset(PHASE_PLAYING);
        }
    }

    void restart() {
        reset(PHASE_PLAYING);
    }

    private void reset(int nextPhase) {
        phase = nextPhase;
        bubbles.clear();
        scoreInt = 0;
        combo = 1;
        timeLeft = POPPER_SECONDS;
        time = 0f;
        spawnAccum = 0f;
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

        float remaining = timeLeft - dt;
        if (remaining <= 0f) {
            phase = PHASE_DONE;
            timeLeft = 0f;
            time += dt;
            return;
        }

        int previousCount = bubbles.size();
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble bubble = bubbles.get(i);
            float y = bubble.y - bubble.speed * dt;
            if (y < -bubble.radius) {
                bubbles.remove(i);
            } else {
                float x = bubble.x + (float) Math.sin(time * 1.7f + bubble.phase)
                        * bubble.drift * dt;
                bubble.x = Math.max(bubble.radius, Math.min(width - bubble.radius, x));
                bubble.y = y;
            }
        }
        if (bubbles.size() < previousCount) {
            combo = 1;
        }

        spawnAccum += dt;
        float interval = Math.max(0.3f, 0.65f - scoreInt * 0.004f);
        float nextTime = time + dt;
        while (spawnAccum >= interval) {
            spawnAccum -= interval;
            boolean lure = random.nextFloat() < 0.12f;
            float sizeRoll = random.nextFloat();
            float baseRadius;
            int points;
            if (lure) {
                baseRadius = LURE_RADIUS;
                points = 0;
            } else if (sizeRoll < 0.5f) {
                baseRadius = SMALL_RADIUS;
                points = 1;
            } else if (sizeRoll < 0.85f) {
                baseRadius = MEDIUM_RADIUS;
                points = 2;
            } else {
                baseRadius = LARGE_RADIUS;
                points = 3;
            }
            float radius = baseRadius * radiusScale;
            Bubble bubble = new Bubble();
            bubble.radius = radius;
            bubble.x = radius + random.nextFloat() * Math.max(0f, width - radius * 2f);
            bubble.y = height + radius;
            bubble.speed = height * (0.09f + random.nextFloat() * 0.07f)
                    * (lure ? 1.2f : 1f);
            bubble.drift = width * 0.01f;
            bubble.phase = random.nextFloat() * 6.2832f;
            bubble.points = points;
            bubble.lure = lure;
            bubbles.add(bubble);
        }

        timeLeft = remaining;
        time = nextTime;
    }

    void tap(float tapX, float tapY) {
        if (phase != PHASE_PLAYING) {
            return;
        }
        Bubble hit = null;
        for (int i = bubbles.size() - 1; i >= 0; i--) {
            Bubble bubble = bubbles.get(i);
            float dx = tapX - bubble.x;
            float dy = tapY - bubble.y;
            float reach = bubble.radius * 2f;
            if (dx * dx + dy * dy <= reach * reach) {
                hit = bubble;
                break;
            }
        }
        if (hit == null) {
            return;
        }
        bubbles.remove(hit);
        if (hit.lure) {
            timeLeft = Math.max(0f, timeLeft - 3f);
            combo = 1;
        } else {
            scoreInt += hit.points * combo;
            combo = Math.min(5, combo + 1);
        }
    }

    int getPhase() {
        return phase;
    }

    int getScore() {
        return scoreInt;
    }

    int getCombo() {
        return combo;
    }

    float getTimeLeft() {
        return timeLeft;
    }

    float getTime() {
        return time;
    }

    List<Bubble> getBubbles() {
        return bubbles;
    }
}
