package id.neotica.tethys.legacy;

import java.util.Random;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyBubblePopperTest {
    private LegacyBubblePopper newGame() {
        LegacyBubblePopper game = new LegacyBubblePopper(new Random(1L));
        game.setBounds(320f, 480f, 1f);
        return game;
    }

    private LegacyBubblePopper.Bubble bubble(float x, float y, float radius,
                                             int points, boolean lure) {
        LegacyBubblePopper.Bubble bubble = new LegacyBubblePopper.Bubble();
        bubble.x = x;
        bubble.y = y;
        bubble.radius = radius;
        bubble.points = points;
        bubble.lure = lure;
        return bubble;
    }

    @Test
    public void startsAndPopsBubblesWithCombo() {
        LegacyBubblePopper game = newGame();
        assertEquals(LegacyBubblePopper.PHASE_READY, game.getPhase());
        game.start();
        assertEquals(LegacyBubblePopper.PHASE_PLAYING, game.getPhase());
        game.getBubbles().add(bubble(100f, 100f, 34f, 1, false));
        game.tap(100f, 100f);
        assertEquals(1, game.getScore());
        assertEquals(2, game.getCombo());
        assertTrue(game.getBubbles().isEmpty());

        game.getBubbles().add(bubble(120f, 120f, 40f, 2, false));
        game.tap(120f, 120f);
        assertEquals(5, game.getScore());
        assertEquals(3, game.getCombo());
    }

    @Test
    public void lureCostsThreeSecondsAndResetsCombo() {
        LegacyBubblePopper game = newGame();
        game.start();
        game.getBubbles().add(bubble(100f, 100f, 34f, 1, false));
        game.tap(100f, 100f);
        assertEquals(2, game.getCombo());

        game.getBubbles().add(bubble(140f, 140f, 36f, 0, true));
        game.tap(140f, 140f);
        assertEquals(1, game.getCombo());
        assertEquals(1, game.getScore());
        assertEquals(42f, game.getTimeLeft(), 0.001f);
    }

    @Test
    public void updateSpawnsBubblesAndExpiresTimer() {
        LegacyBubblePopper game = newGame();
        game.start();
        for (int i = 0; i < 3; i++) {
            game.update(0.25f);
        }
        assertFalse(game.getBubbles().isEmpty());
        for (int i = 0; i < 200 && game.getPhase() != LegacyBubblePopper.PHASE_DONE; i++) {
            game.update(0.25f);
        }
        assertEquals(LegacyBubblePopper.PHASE_DONE, game.getPhase());
        assertEquals(0f, game.getTimeLeft(), 0.001f);
    }

    @Test
    public void tappingOutsideBubbleDoesNothing() {
        LegacyBubblePopper game = newGame();
        game.start();
        game.getBubbles().add(bubble(100f, 100f, 34f, 1, false));
        game.tap(300f, 300f);
        assertEquals(0, game.getScore());
        assertEquals(1, game.getBubbles().size());
    }
}
