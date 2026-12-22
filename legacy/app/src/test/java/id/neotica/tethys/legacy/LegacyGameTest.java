package id.neotica.tethys.legacy;

import java.util.Random;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LegacyGameTest {
    private LegacyGame newGame(boolean hatched, long now) {
        LegacyState state = new LegacyState(
                0, LegacyRules.THEME_GREEN, 70f, 70f, 80f,
                hatched ? now - 1000L : 0L, now - 1000L
        );
        LegacyGame game = new LegacyGame(state, new Random(1L));
        game.setBounds(320f, 480f);
        return game;
    }

    @Test
    public void hatchCreatesTankLife() {
        LegacyGame game = newGame(false, 5000000L);
        assertFalse(game.hatched);
        assertTrue(game.fish.isEmpty());
        assertTrue(game.hatch(5000000L));
        assertTrue(game.hatched);
        assertEquals(5000000L, game.state.bornAtMillis);
        assertEquals(LegacyGame.MINNOW_COUNT + LegacyGame.PUFFER_COUNT, game.fish.size());
        int minnows = 0;
        int puffers = 0;
        for (int i = 0; i < game.fish.size(); i++) {
            if (game.fish.get(i).species == LegacyGame.SPECIES_MINNOW) {
                minnows++;
            } else if (game.fish.get(i).species == LegacyGame.SPECIES_PUFFER) {
                puffers++;
            }
        }
        assertEquals(LegacyGame.MINNOW_COUNT, minnows);
        assertEquals(LegacyGame.PUFFER_COUNT, puffers);
        assertFalse(game.hatch(5000001L));
    }

    @Test
    public void sharkEatsPelletAndGainsNeeds() {
        LegacyGame game = newGame(true, 5000000L);
        game.state.hunger = 60f;
        game.state.joy = 60f;
        game.dropPellet(game.sharkX + 5f, game.sharkY);
        game.update(0.05f);
        assertFalse(game.pelletActive);
        assertEquals(78f, game.state.hunger, 0.1f);
        assertEquals(62f, game.state.joy, 0.1f);
    }

    @Test
    public void hungrySharkHuntsMinnowButNotPuffer() {
        LegacyGame game = newGame(true, 5000000L);
        game.state.hunger = 20f;
        LegacyGame.Fish minnow = game.fish.get(0);
        for (int i = 0; i < game.fish.size(); i++) {
            if (game.fish.get(i).species == LegacyGame.SPECIES_MINNOW) {
                minnow = game.fish.get(i);
                break;
            }
        }
        minnow.x = game.sharkX + 3f;
        minnow.y = game.sharkY;
        game.update(0.01f);
        assertEquals(1, game.state.totalFishEaten);
        assertFalse(minnow.alive);
        assertTrue(minnow.respawnTimer > 0f);
        assertEquals(32f, game.state.hunger, 0.1f);
    }

    @Test
    public void pettingRaisesJoyWithCooldown() {
        LegacyGame game = newGame(true, 5000000L);
        game.state.joy = 70f;
        assertTrue(game.petShark());
        assertEquals(76f, game.state.joy, 0.1f);
        assertFalse(game.petShark());
        game.update(0.2f);
        game.update(0.2f);
        assertTrue(game.state.joy > 75f);
        assertTrue(game.petShark());
    }

    @Test
    public void tappingFishScaresItAway() {
        LegacyGame game = newGame(true, 5000000L);
        LegacyGame.Fish fish = game.fish.get(0);
        fish.x = 160f;
        fish.y = 240f;
        assertTrue(game.scareFishAt(158f, 240f));
        assertEquals(2.0f, fish.scareTimer, 0.001f);
        assertTrue(Math.abs(fish.targetX - 160f) > 10f || Math.abs(fish.targetY - 240f) > 10f);
    }

    @Test
    public void draggingClampsSharkInsideWater() {
        LegacyGame game = newGame(true, 5000000L);
        game.beginDrag();
        game.dragSharkTo(-1000f, 99999f);
        assertTrue(game.sharkX >= game.waterLeft);
        assertTrue(game.sharkX <= game.waterRight);
        assertTrue(game.sharkY >= game.waterTop);
        assertTrue(game.sharkY <= game.waterBottom);
        game.endDrag();
        assertFalse(game.dragging);
    }

    @Test
    public void importStateRebuildsTankAndTheme() {
        LegacyGame game = newGame(false, 5000000L);
        LegacyState imported = new LegacyState(9, 2, 45f, 55f, 60f, 4000000L, 0L,
                7, 11, 4);
        game.importState(imported, 6000000L);
        assertTrue(game.hatched);
        assertEquals(9, game.state.totalFishEaten);
        assertEquals(2, game.state.themeIndex);
        assertEquals(4000000L, game.state.bornAtMillis);
        assertEquals(7, game.state.reefBest);
        assertEquals(11, game.state.bubbleBest);
        assertEquals(4, game.state.pearlBest);
        assertEquals(LegacyGame.MINNOW_COUNT + LegacyGame.PUFFER_COUNT, game.fish.size());
    }

    @Test
    public void resetReturnsToEgg() {
        LegacyGame game = newGame(true, 5000000L);
        game.state.reefBest = 10;
        game.state.bubbleBest = 20;
        game.state.pearlBest = 30;
        game.dropPellet(100f, 100f);
        game.resetToEgg();
        assertFalse(game.hatched);
        assertFalse(game.pelletActive);
        assertTrue(game.fish.isEmpty());
        assertEquals(0, game.state.totalFishEaten);
        assertEquals(0L, game.state.bornAtMillis);
        assertEquals(LegacyRules.THEME_GREEN, game.state.themeIndex);
        assertEquals(0, game.state.reefBest);
        assertEquals(0, game.state.bubbleBest);
        assertEquals(0, game.state.pearlBest);
    }
}
