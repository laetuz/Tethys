package id.neotica.tethys.legacy;

import java.util.Random;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyReefRunTest {
    private LegacyReefRun newGame() {
        LegacyReefRun game = new LegacyReefRun(new Random(1L));
        game.setBounds(320f, 480f, 100f, 30f);
        return game;
    }

    @Test
    public void startsReadyAndFlapsOnTap() {
        LegacyReefRun game = newGame();
        assertEquals(LegacyReefRun.PHASE_READY, game.getPhase());
        game.update(0.05f);
        assertTrue(game.getPlayerY() > 0f);
        game.tap();
        assertEquals(LegacyReefRun.PHASE_PLAYING, game.getPhase());
        assertTrue(game.getPlayerVy() < 0f);
        float before = game.getPlayerVy();
        game.update(0.05f);
        assertTrue(game.getPlayerVy() > before);
    }

    @Test
    public void fallingOutOfBoundsEndsRun() {
        LegacyReefRun game = newGame();
        game.tap();
        for (int i = 0; i < 120 && game.getPhase() != LegacyReefRun.PHASE_DEAD; i++) {
            game.update(0.05f);
        }
        assertEquals(LegacyReefRun.PHASE_DEAD, game.getPhase());
    }

    @Test
    public void passingObstacleIncrementsScore() {
        LegacyReefRun game = newGame();
        game.tap();
        LegacyReefRun.Obstacle obstacle = new LegacyReefRun.Obstacle();
        obstacle.x = game.getPlayerX() - game.getObstacleWidth() - 2f;
        obstacle.gapCenter = game.getPlayerY() + game.getPlayerH() * 0.5f;
        obstacle.gapHeight = 480f * 0.30f;
        obstacle.passed = false;
        game.getObstacles().add(obstacle);
        game.update(0.01f);
        assertEquals(1, game.getScore());
        assertTrue(obstacle.passed);
    }

    @Test
    public void spawnsObstaclesWhilePlaying() {
        LegacyReefRun game = newGame();
        game.tap();
        for (int i = 0; i < 120 && game.getObstacles().isEmpty()
                && game.getPhase() != LegacyReefRun.PHASE_DEAD; i++) {
            if (game.getPlayerY() > 480f * 0.55f) {
                game.tap();
            }
            game.update(0.05f);
        }
        assertEquals(LegacyReefRun.PHASE_PLAYING, game.getPhase());
        assertFalse(game.getObstacles().isEmpty());
    }

    @Test
    public void restartResetsScoreAndObstacles() {
        LegacyReefRun game = newGame();
        game.tap();
        LegacyReefRun.Obstacle obstacle = new LegacyReefRun.Obstacle();
        obstacle.x = 0f;
        obstacle.gapCenter = 240f;
        obstacle.gapHeight = 100f;
        game.getObstacles().add(obstacle);
        game.restart();
        assertEquals(LegacyReefRun.PHASE_PLAYING, game.getPhase());
        assertEquals(0, game.getScore());
        assertTrue(game.getObstacles().isEmpty());
        assertTrue(game.getPlayerVy() < 0f);
    }
}
