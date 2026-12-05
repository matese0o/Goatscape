import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration tests: a whole {@link GameSession} with its player, spawner,
 * collision manager and objects working together, but no window.
 */
class GameSessionTest {

    // ---------------------------------------------------------------- states

    @Test
    @DisplayName("The briefing card waits until the player presses START")
    void briefingWaits() {
        GameSession s = TestSupport.newSession(true, new ArrayList<>(), 1);
        for (int i = 0; i < 500; i++) s.update();
        assertEquals(GameState.BRIEFING, s.getState());
        assertEquals(0, s.altitude());
        s.startCountdown();
        assertEquals(GameState.COUNTDOWN, s.getState());
    }

    @Test
    @DisplayName("The 3-2-1 countdown leads into the climb")
    void countdownLeadsToPlaying() {
        List<String> sounds = new ArrayList<>();
        GameSession s = TestSupport.newSession(false, sounds, 1);
        assertEquals(GameState.COUNTDOWN, s.getState());
        for (int i = 0; i < 3 * GameSession.COUNTDOWN_STEP - 1; i++) s.update();
        assertEquals(GameState.COUNTDOWN, s.getState());
        s.update();
        assertEquals(GameState.PLAYING, s.getState());
        assertTrue(sounds.contains("go"));
    }

    @Test
    @DisplayName("Pause freezes the climb and resumes where it left off")
    void pauseAndResume() {
        GameSession s = TestSupport.playing();
        for (int i = 0; i < 50; i++) s.update();
        int score = s.score();
        s.togglePause();
        assertEquals(GameState.PAUSED, s.getState());
        for (int i = 0; i < 200; i++) s.update();
        assertEquals(score, s.score(), "nothing moves while paused");
        s.togglePause();
        assertEquals(GameState.PLAYING, s.getState());
    }

    @Test
    @DisplayName("Pausing during the countdown resumes the countdown")
    void pauseDuringCountdown() {
        GameSession s = TestSupport.newSession(false, new ArrayList<>(), 1);
        s.update();
        s.togglePause();
        s.togglePause();
        assertEquals(GameState.COUNTDOWN, s.getState());
    }

    @Test
    @DisplayName("You can't pause the briefing or the game-over screen")
    void pauseIgnoredOutsideTheClimb() {
        GameSession s = TestSupport.newSession(true, new ArrayList<>(), 1);
        s.togglePause();
        assertEquals(GameState.BRIEFING, s.getState());
    }

    @Test
    @DisplayName("Dashing only works during the climb")
    void dashOnlyWhilePlaying() {
        GameSession s = TestSupport.newSession(false, new ArrayList<>(), 1);
        s.tryDash();
        assertFalse(s.getPlayer().isDashing());
        for (int i = 0; i < 3 * GameSession.COUNTDOWN_STEP; i++) s.update();
        s.tryDash();
        assertTrue(s.getPlayer().isDashing());
        assertTrue(s.isDashUsed());
    }

    // ------------------------------------------------------------- climbing

    @Test
    @DisplayName("Altitude and score rise as the goat climbs")
    void climbingScores() {
        GameSession s = TestSupport.playing();
        for (int i = 0; i < 100; i++) s.update();
        assertEquals(10, s.altitude());
        assertTrue(s.score() >= 100);
    }

    @Test
    @DisplayName("The hourglass halves the climbing speed")
    void hourglassSlowsTime() {
        GameSession s = TestSupport.playing();
        s.addPickup(TestSupport.onGoat(s, new Hourglass(0, 0)));
        s.update();
        int before = s.altitude();
        for (int i = 0; i < 100; i++) s.update();
        assertEquals(5, s.altitude() - before, 1);
    }

    // ------------------------------------------------------------ collisions

    @Test
    @DisplayName("A rock landing on the goat costs a heart and shatters")
    void rockHit() {
        List<String> sounds = new ArrayList<>();
        GameSession s = TestSupport.playing(sounds);
        Rock rock = TestSupport.rockOnGoat(s);
        s.addHazard(rock);
        s.update();
        assertEquals(2, s.getPlayer().getLives());
        assertFalse(s.getHazards().contains(rock));
        assertTrue(sounds.contains("hit"));
    }

    @Test
    @DisplayName("No damage while dashing")
    void dashDodges() {
        GameSession s = TestSupport.playing();
        s.tryDash();
        s.addHazard(TestSupport.rockOnGoat(s));
        s.update();
        assertEquals(Player.MAX_LIVES, s.getPlayer().getLives());
    }

    @Test
    @DisplayName("A helmet saves the goat from one rock")
    void helmetSaves() {
        GameSession s = TestSupport.playing();
        s.addPickup(TestSupport.onGoat(s, new Helmet(0, 0)));
        s.update();
        assertTrue(s.getPlayer().hasHelmet());
        s.addHazard(TestSupport.rockOnGoat(s));
        s.update();
        assertEquals(Player.MAX_LIVES, s.getPlayer().getLives());
        assertFalse(s.getPlayer().hasHelmet());
    }

    @Test
    @DisplayName("Edelweiss is worth 250, or 500 with DOUBLE POINTS")
    void edelweissPoints() {
        GameSession s = TestSupport.playing();
        int before = s.score();
        s.addPickup(TestSupport.onGoat(s, new Edelweiss(0, 0)));
        s.update();
        assertEquals(before + 1 + Edelweiss.POINTS, s.score());

        s.startCrateEffect(CrateEffect.DOUBLE_POINTS);
        before = s.score();
        s.addPickup(TestSupport.onGoat(s, new Edelweiss(0, 0)));
        s.update();
        assertEquals(before + 2 + 2 * Edelweiss.POINTS, s.score());
    }

    @Test
    @DisplayName("Each pickup type does something different (polymorphism)")
    void pickupsBehaveDifferently() {
        GameSession s = TestSupport.playing();
        List<Pickup> all = List.of(new Edelweiss(0, 0), new Helmet(0, 0), new Hourglass(0, 0));
        for (Pickup p : all) TestSupport.onGoat(s, p).onCollide(s);
        assertTrue(s.score() >= Edelweiss.POINTS);
        assertTrue(s.getPlayer().hasHelmet());
        assertEquals(GameSession.SLOWMO_FRAMES, s.getSlowMotion());
        for (Pickup p : all) assertTrue(p.isRemoved());
    }

    @Test
    @DisplayName("Standing in the avalanche's gap is safe; anywhere else is a hit")
    void avalancheGap() {
        GameSession s = TestSupport.playing();
        Player p = s.getPlayer();
        int left = s.left(), right = s.right();
        int gapW = Player.WIDTH * 3 + 40;

        Avalanche safe = new Avalanche(left, right, p.centerX() - gapW / 2, gapW, 0);
        safe.setPosition(left, p.getBounds().y);
        assertFalse(safe.collidesWith(p.getBounds()));

        Avalanche deadly = new Avalanche(left, right, left, gapW, 0);
        deadly.setPosition(left, p.getBounds().y);
        assertTrue(deadly.collidesWith(p.getBounds()));
    }

    @Test
    @DisplayName("Losing the last heart ends the run and saves the score")
    void gameOverSavesRun() {
        List<String> sounds = new ArrayList<>();
        GameSession s = TestSupport.playing(sounds);
        for (int i = 0; i < 300; i++) s.update(); // climb a little first
        for (int hit = 0; hit < Player.MAX_LIVES; hit++) {
            while (s.getPlayer().isInvulnerable()) s.getPlayer().tickTimers();
            s.addHazard(TestSupport.rockOnGoat(s));
            s.update();
        }
        assertEquals(GameState.GAME_OVER, s.getState());
        assertTrue(sounds.contains("bleat"));
        Save save = Save.get();
        assertEquals(1, save.runs());
        assertEquals(s.score(), save.bestScore());
        assertTrue(s.isNewBest());
    }

    @Test
    @DisplayName("Hazard warnings drop the hazard when they run out")
    void warningLaunchesHazard() {
        GameSession s = TestSupport.playing();
        Pebble pebble = new Pebble(s.left() + 10, -30, 28, 24, 6);
        s.addWarning(new Warning(pebble));
        for (int i = 0; i < pebble.warningDelay() - 1; i++) s.update();
        assertFalse(s.getHazards().contains(pebble));
        s.update();
        assertTrue(s.getHazards().contains(pebble));
    }

    @Test
    @DisplayName("A long random run never crashes and keeps the goat on the cliff")
    void longRandomRun() {
        Random input = new Random(7);
        GameSession s = TestSupport.playing();
        for (int i = 0; i < 20_000 && s.getState() != GameState.GAME_OVER; i++) {
            if (i % 15 == 0) s.setInput(input.nextInt(3) - 1, input.nextInt(3) - 1);
            if (i % 97 == 0) s.tryDash();
            s.update();
            Player p = s.getPlayer();
            assertTrue(p.getX() >= s.left() && p.getX() <= s.right() - Player.WIDTH);
            assertTrue(p.getY() >= 0 && p.getY() <= s.height() - Player.HEIGHT);
        }
        assertTrue(s.altitude() > 0);
    }
}
