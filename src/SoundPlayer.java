/**
 * Plays a sound effect by name. The game logic only knows this interface, so
 * it can run with real audio ({@link MusicManager}) or silently in tests.
 */
@FunctionalInterface
public interface SoundPlayer {
    void playSFX(String name);
}
