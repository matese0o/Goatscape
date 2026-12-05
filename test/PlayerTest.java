import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for the goat on its own: hearts, helmet, dash and movement. */
class PlayerTest {
    private Player player;

    @BeforeEach
    void setUp() {
        player = new Player(400, 500, Skin.CLASSIC);
    }

    @Test
    @DisplayName("A new goat has 3 hearts and no helmet")
    void startsWithThreeHearts() {
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertFalse(player.hasHelmet());
        assertFalse(player.isInvulnerable());
    }

    @Test
    @DisplayName("A hit without a helmet costs a heart and gives a moment of invincibility")
    void hitLosesHeart() {
        assertEquals(Player.HitResult.LOST_HEART, player.takeHit());
        assertEquals(2, player.getLives());
        assertTrue(player.isInvulnerable());
    }

    @Test
    @DisplayName("A helmet blocks one hit, then is gone")
    void helmetBlocksOneHit() {
        player.giveHelmet();
        assertEquals(Player.HitResult.BLOCKED_BY_HELMET, player.takeHit());
        assertEquals(Player.MAX_LIVES, player.getLives());
        assertFalse(player.hasHelmet());
        assertTrue(player.isInvulnerable());
    }

    @Test
    @DisplayName("The third hit is out of hearts")
    void thirdHitEndsRun() {
        player.takeHit();
        player.takeHit();
        assertEquals(Player.HitResult.OUT_OF_HEARTS, player.takeHit());
        assertEquals(0, player.getLives());
    }

    @Test
    @DisplayName("Invincibility wears off after HIT_INVULN frames")
    void invincibilityWearsOff() {
        player.takeHit();
        for (int i = 0; i < Player.HIT_INVULN - 1; i++) player.tickTimers();
        assertTrue(player.isInvulnerable());
        player.tickTimers();
        assertFalse(player.isInvulnerable());
    }

    @Test
    @DisplayName("Extra hearts never go above the maximum")
    void addLifeCapsAtMax() {
        player.addLife();
        assertEquals(Player.MAX_LIVES, player.getLives());
        player.takeHit();
        player.addLife();
        assertEquals(Player.MAX_LIVES, player.getLives());
    }

    @Test
    @DisplayName("Walking moves at the given speed and turns the goat")
    void walking() {
        player.move(-1, 0, false, 8);
        assertEquals(392, player.getX(), 1e-9);
        assertTrue(player.isFacingLeft());
        player.move(1, 1, false, 8);
        assertEquals(400, player.getX(), 1e-9);
        assertEquals(508, player.getY(), 1e-9);
        assertFalse(player.isFacingLeft());
    }

    @Test
    @DisplayName("On ice the goat keeps sliding after the key is released")
    void iceKeepsMomentum() {
        for (int i = 0; i < 20; i++) player.move(1, 0, true, 8);
        double x = player.getX();
        player.move(0, 0, true, 8);
        assertTrue(player.getX() > x, "still sliding right");
        player.move(0, 0, false, 8);
        assertEquals(0, player.getVx(), 1e-9, "stops at once off the ice");
    }

    @Test
    @DisplayName("Clamping keeps the goat on the cliff")
    void clampKeepsOnCliff() {
        player.setPosition(-50, -50);
        player.clampTo(100, 600, 700);
        assertEquals(100, player.getX(), 1e-9);
        assertEquals(0, player.getY(), 1e-9);
        player.setPosition(5000, 5000);
        player.clampTo(100, 600, 700);
        assertEquals(600 - Player.WIDTH, player.getX(), 1e-9);
        assertEquals(700 - Player.HEIGHT, player.getY(), 1e-9);
    }

    @Test
    @DisplayName("Dashing makes the goat untouchable, then needs a cooldown")
    void dashAndCooldown() {
        assertTrue(player.startDash(1, 0));
        assertTrue(player.isDashing());
        assertTrue(player.isInvulnerable());
        assertFalse(player.startDash(1, 0), "can't dash again straight away");

        for (int i = 0; i < Player.DASH_FRAMES; i++) player.move(0, 0, false, 8);
        assertFalse(player.isDashing());
        assertTrue(player.getX() > 400 + 100, "dash covered ground");

        for (int i = 0; i < Player.DASH_COOLDOWN; i++) player.tickTimers();
        assertEquals(1.0, player.dashReadiness(), 1e-9);
        assertTrue(player.startDash(0, -1));
    }

    @Test
    @DisplayName("A dash with no direction goes the way the goat faces")
    void dashFacingDirection() {
        player.move(-1, 0, false, 8); // face left
        double x = player.getX();
        player.startDash(0, 0);
        player.move(0, 0, false, 8);
        assertTrue(player.getX() < x);
    }
}
