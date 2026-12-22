package id.neotica.tethys.legacy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class LegacyReefRun {
    static final int PHASE_READY = 0;
    static final int PHASE_PLAYING = 1;
    static final int PHASE_DEAD = 2;

    static final class Obstacle {
        float x;
        float gapCenter;
        float gapHeight;
        int variant;
        boolean passed;
    }

    private final Random random;
    private final List<Obstacle> obstacles = new ArrayList<Obstacle>();

    private float width;
    private float height;
    private float playerX;
    private float playerW;
    private float playerH;
    private float obstacleWidth;
    private float gapHeight;
    private float margin;
    private float scrollSpeed;
    private float spawnDistance;
    private float gravity;
    private float flapVelocity;

    private int phase = PHASE_READY;
    private float playerY;
    private float playerVy;
    private float time;
    private float spawnAccum;
    private int score;

    LegacyReefRun(Random random) {
        this.random = random;
    }

    void setBounds(float width, float height, float playerW, float playerH) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        this.width = width;
        this.height = height;
        this.playerW = Math.max(1f, playerW);
        this.playerH = Math.max(1f, playerH);
        playerX = width * 0.18f;
        obstacleWidth = width * 0.10f;
        gapHeight = height * 0.30f;
        margin = height * 0.16f;
        scrollSpeed = width * 0.42f;
        spawnDistance = width * 0.80f;
        gravity = height * 2.1f;
        flapVelocity = -height * 0.85f;
        phase = PHASE_READY;
        playerY = height * 0.68f;
        playerVy = 0f;
        time = 0f;
        spawnAccum = 0f;
        score = 0;
        obstacles.clear();
    }

    void tap() {
        if (phase == PHASE_READY) {
            phase = PHASE_PLAYING;
            playerVy = flapVelocity;
            obstacles.clear();
            score = 0;
            spawnAccum = 0f;
        } else if (phase == PHASE_PLAYING) {
            playerVy = flapVelocity;
        }
    }

    void restart() {
        phase = PHASE_PLAYING;
        playerY = height * 0.68f;
        playerVy = flapVelocity;
        time = 0f;
        spawnAccum = 0f;
        score = 0;
        obstacles.clear();
    }

    void update(float dt) {
        if (dt <= 0f) {
            return;
        }
        if (dt > 0.25f) {
            dt = 0.25f;
        }
        time += dt;
        if (phase == PHASE_READY) {
            playerY = height * 0.68f + (float) Math.sin(time * 2.4f) * height * 0.02f;
            return;
        }
        if (phase == PHASE_DEAD) {
            return;
        }

        float vy = playerVy + gravity * dt;
        float y = playerY + vy * dt;

        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obstacle obstacle = obstacles.get(i);
            obstacle.x -= scrollSpeed * dt;
            if (obstacle.x + obstacleWidth <= -20f) {
                obstacles.remove(i);
            }
        }

        spawnAccum += scrollSpeed * dt;
        if (spawnAccum >= spawnDistance) {
            spawnAccum -= spawnDistance;
            float minCenter = margin + gapHeight * 0.5f;
            float maxCenter = height - gapHeight * 0.5f - margin;
            float gapCenter = maxCenter > minCenter
                    ? minCenter + random.nextFloat() * (maxCenter - minCenter)
                    : height * 0.5f;
            Obstacle obstacle = new Obstacle();
            obstacle.x = width + obstacleWidth;
            obstacle.gapCenter = gapCenter;
            obstacle.gapHeight = gapHeight;
            obstacle.variant = random.nextInt(2);
            obstacle.passed = false;
            obstacles.add(obstacle);
        }

        for (int i = 0; i < obstacles.size(); i++) {
            Obstacle obstacle = obstacles.get(i);
            if (!obstacle.passed && obstacle.x + obstacleWidth < playerX) {
                score++;
                obstacle.passed = true;
            }
        }

        float hitW = playerW * 0.6f;
        float hitH = playerH * 0.7f;
        float hitLeft = playerX + (playerW - hitW) * 0.5f;
        float hitRight = hitLeft + hitW;
        float hitTop = y + (playerH - hitH) * 0.5f;
        float hitBottom = hitTop + hitH;

        boolean dead = hitTop < 0f || hitBottom > height;
        if (!dead) {
            for (int i = 0; i < obstacles.size(); i++) {
                Obstacle obstacle = obstacles.get(i);
                float gapTop = obstacle.gapCenter - obstacle.gapHeight * 0.5f;
                float gapBottom = obstacle.gapCenter + obstacle.gapHeight * 0.5f;
                boolean overlapX = hitRight > obstacle.x
                        && hitLeft < obstacle.x + obstacleWidth;
                if (overlapX && (hitTop < gapTop || hitBottom > gapBottom)) {
                    dead = true;
                    break;
                }
            }
        }

        playerY = Math.max(-playerH, Math.min(height, y));
        playerVy = vy;
        if (dead) {
            phase = PHASE_DEAD;
        }
    }

    int getPhase() {
        return phase;
    }

    int getScore() {
        return score;
    }

    float getPlayerY() {
        return playerY;
    }

    float getPlayerVy() {
        return playerVy;
    }

    float getTime() {
        return time;
    }

    float getPlayerX() {
        return playerX;
    }

    float getPlayerW() {
        return playerW;
    }

    float getPlayerH() {
        return playerH;
    }

    float getObstacleWidth() {
        return obstacleWidth;
    }

    List<Obstacle> getObstacles() {
        return obstacles;
    }
}
