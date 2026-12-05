/**
 * The states of one run, and which moves between them are allowed:
 *
 * <pre>
 * BRIEFING -> COUNTDOWN -> PLAYING -> GAME_OVER
 *                 |  ^        |  ^
 *                 v  |        v  |
 *                 PAUSED <----+--+
 * </pre>
 *
 * PAUSED returns to whichever state it was entered from.
 */
public enum GameState {
    /** The how-to-play card, before the countdown. */
    BRIEFING,
    /** 3-2-1 before the climb starts. */
    COUNTDOWN,
    /** The climb itself. */
    PLAYING,
    PAUSED,
    /** Out of hearts. A new run starts a new session. */
    GAME_OVER;

    public boolean canMoveTo(GameState next) {
        return switch (this) {
            case BRIEFING -> next == COUNTDOWN;
            case COUNTDOWN -> next == PLAYING || next == PAUSED;
            case PLAYING -> next == PAUSED || next == GAME_OVER;
            case PAUSED -> next == COUNTDOWN || next == PLAYING;
            case GAME_OVER -> false;
        };
    }
}
