package id.neotica.tethys.legacy;

import java.util.Random;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LegacyPearlDiveTest {
    private LegacyPearlDive newGame() {
        return new LegacyPearlDive(new Random(1L));
    }

    private void advanceUntil(LegacyPearlDive game, float maxDistance) {
        for (int i = 0; i < 2000; i++) {
            game.update(0.01f);
            if (Math.abs(game.getMarker() - game.getZoneCenter()) <= maxDistance) {
                return;
            }
        }
    }

    @Test
    public void tapStartsRun() {
        LegacyPearlDive game = newGame();
        assertEquals(LegacyPearlDive.PHASE_READY, game.getPhase());
        game.tap();
        assertEquals(LegacyPearlDive.PHASE_PLAYING, game.getPhase());
        assertEquals(3, game.getLives());
        assertEquals(0, game.getPearls());
    }

    @Test
    public void perfectCenterGivesTwoPearlsAndTightensZone() {
        LegacyPearlDive game = newGame();
        game.tap();
        float startSpeed = game.getSpeed();
        float startZone = game.getZoneWidth();
        advanceUntil(game, game.getZoneWidth() / 6f);
        game.tap();
        assertEquals(2, game.getPearls());
        assertEquals(1, game.getPerfects());
        assertEquals(3, game.getLives());
        assertTrue(game.getSpeed() > startSpeed);
        assertTrue(game.getZoneWidth() < startZone);
        assertEquals("PERFECT +2", game.getMessage());
    }

    @Test
    public void zoneHitGivesOnePearl() {
        LegacyPearlDive game = newGame();
        game.tap();
        advanceUntil(game, game.getZoneWidth() * 0.4f);
        game.tap();
        assertEquals(1, game.getPearls());
        assertEquals(0, game.getPerfects());
    }

    @Test
    public void missesCostLivesAndEndRun() {
        LegacyPearlDive game = newGame();
        game.tap();
        for (int life = 3; life > 0; life--) {
            for (int i = 0; i < 2000; i++) {
                game.update(0.01f);
                if (Math.abs(game.getMarker() - game.getZoneCenter())
                        > game.getZoneWidth() * 0.5f + 0.05f) {
                    break;
                }
            }
            game.tap();
            assertEquals(life - 1, game.getLives());
        }
        assertEquals(LegacyPearlDive.PHASE_DONE, game.getPhase());
        assertEquals(0, game.getPearls());
    }
}
