/**
 * Sound for the browser version. CheerpJ has no Java sound devices, so when
 * {@link App#isWeb()} is true, {@link MusicManager} sends its sounds here and
 * the play page plays them with the browser's own audio.
 *
 * Each method is implemented in JavaScript, in {@code server/public/play/index.html}
 * ({@code Java_WebAudio_playMusic} and so on). They return straight away.
 * On the desktop they are never called.
 */
final class WebAudio {
    private WebAudio() {}

    /** Starts a music track, e.g. {@code menu-music.wav}, at a 0-10 volume level. */
    static native void playMusic(String name, boolean loop, int level);

    static native void stopMusic();

    /** Changes the playing track's 0-10 volume level. */
    static native void setMusicLevel(int level);

    /** Plays a sound effect, e.g. {@code hit} or {@code click.wav}, at a 0-10 volume level. */
    static native void playSound(String name, int level);
}
