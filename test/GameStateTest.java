import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** The allowed moves between game states (the state diagram). */
class GameStateTest {

    @Test
    void briefingOnlyLeadsToCountdown() {
        assertTrue(GameState.BRIEFING.canMoveTo(GameState.COUNTDOWN));
        assertFalse(GameState.BRIEFING.canMoveTo(GameState.PLAYING));
        assertFalse(GameState.BRIEFING.canMoveTo(GameState.PAUSED));
    }

    @Test
    void countdownLeadsToPlayingOrPause() {
        assertTrue(GameState.COUNTDOWN.canMoveTo(GameState.PLAYING));
        assertTrue(GameState.COUNTDOWN.canMoveTo(GameState.PAUSED));
        assertFalse(GameState.COUNTDOWN.canMoveTo(GameState.GAME_OVER));
    }

    @Test
    void playingCanPauseOrEnd() {
        assertTrue(GameState.PLAYING.canMoveTo(GameState.PAUSED));
        assertTrue(GameState.PLAYING.canMoveTo(GameState.GAME_OVER));
        assertFalse(GameState.PLAYING.canMoveTo(GameState.BRIEFING));
    }

    @Test
    void pausedResumes() {
        assertTrue(GameState.PAUSED.canMoveTo(GameState.PLAYING));
        assertTrue(GameState.PAUSED.canMoveTo(GameState.COUNTDOWN));
        assertFalse(GameState.PAUSED.canMoveTo(GameState.GAME_OVER));
    }

    @Test
    void gameOverIsFinal() {
        for (GameState next : GameState.values()) {
            assertFalse(GameState.GAME_OVER.canMoveTo(next));
        }
    }
}
