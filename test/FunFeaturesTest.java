import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** CLUTCH near misses, the scream, no-hit streaks, quips and lifetime stats. */
class FunFeaturesTest {

    /** A still rock just beside the goat, close enough for a near miss but not touching. */
    private static Rock rockBeside(GameSession s) {
        Player p = s.getPlayer();
        int right = p.getBounds().x + p.getBounds().width;
        // Rock bounds start one fifth in, so place it so the visible part sits 10 px to the right.
        return new Rock(right + 10 - 40 / 5, p.getBounds().y, 40, 36, 3, 0);
    }

    @Test
    @DisplayName("A rock that just misses earns CLUTCH +50 once it is past")
    void clutchBonus() {
        GameSession s = TestSupport.playing();
        Rock rock = rockBeside(s);
        s.addHazard(rock);
        s.update();
        assertEquals(0, s.getClutchCount(), "not yet: the rock hasn't passed");
        int before = s.score();
        for (int i = 0; i < 40; i++) s.update();
        assertEquals(1, s.getClutchCount());
        assertEquals(Player.MAX_LIVES, s.getPlayer().getLives());
        assertTrue(s.score() >= before + GameSession.CLUTCH_POINTS);
        for (int i = 0; i < 40; i++) s.update();
        assertEquals(1, s.getClutchCount(), "only once per rock");
    }

    @Test
    @DisplayName("No CLUTCH while dashing through")
    void noClutchWhileDashing() {
        GameSession s = TestSupport.playing();
        s.tryDash();
        s.addHazard(rockBeside(s));
        for (int i = 0; i < 5; i++) s.update();
        assertEquals(0, s.getClutchCount());
    }

    @Test
    @DisplayName("The scream plays the bleat, then needs a cooldown")
    void scream() {
        List<String> sounds = new ArrayList<>();
        GameSession s = TestSupport.playing(sounds);
        s.scream();
        s.scream();
        assertEquals(1, sounds.stream().filter("bleat"::equals).count());
        for (int i = 0; i < GameSession.SCREAM_COOLDOWN; i++) s.update();
        s.scream();
        assertEquals(2, sounds.stream().filter("bleat"::equals).count());
    }

    @Test
    @DisplayName("The no-hit streak counts up and resets on a hit")
    void streakResets() {
        GameSession s = TestSupport.playing();
        for (int i = 0; i < 100; i++) s.update();
        assertEquals(100, s.getNoHitFrames());
        s.hurtPlayer();
        assertEquals(0, s.getNoHitFrames());
    }

    /** Ends the run with three rocks. */
    private static void loseAllHearts(GameSession s) {
        for (int hit = 0; hit < Player.MAX_LIVES; hit++) {
            while (s.getPlayer().isInvulnerable()) s.getPlayer().tickTimers();
            s.addHazard(TestSupport.rockOnGoat(s));
            s.update();
        }
    }

    @Test
    @DisplayName("Game over shows a quip and saves dashes and edelweiss toward skins")
    void runStatsSaved() {
        GameSession s = TestSupport.playing();
        s.tryDash();
        s.addPickup(TestSupport.onGoat(s, new Edelweiss(0, 0)));
        for (int i = 0; i < Player.DASH_COOLDOWN + 5; i++) s.update();
        loseAllHearts(s);
        assertEquals(GameState.GAME_OVER, s.getState());
        assertFalse(s.getQuip().isEmpty());
        Save save = Save.get();
        assertEquals(1, save.totalDashes());
        assertEquals(1, save.totalEdelweiss());
    }

    @Test
    @DisplayName("The 10th run unlocks DRIP and shows it on the game-over screen")
    void tenthRunUnlocksDrip() {
        GameSession s = TestSupport.playing();   // fresh save
        for (int i = 0; i < 9; i++) Save.get().recordRun(0, 0);
        assertFalse(Skin.DRIP.unlocked());
        loseAllHearts(s);
        assertTrue(Skin.DRIP.unlocked());
        assertEquals(List.of(Skin.DRIP), s.getNewSkins());
    }
}
