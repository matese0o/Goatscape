/**
 * Screen changes in the browser version. Fading one screen into the next with
 * Java drawing is slow in CheerpJ (a see-through layer over the whole screen
 * costs about 9 ms a frame), so the web page does it instead: it copies the
 * screen being left onto a layer above the game and fades that layer out with
 * the browser's own (GPU) animation.
 *
 * Implemented in JavaScript in {@code server/public/index.html}
 * ({@code Java_WebScreen_fadeOut}). On the desktop it is never called.
 */
final class WebScreen {
    private WebScreen() {}

    /** Copies what is on screen now and fades it out over the given time. */
    static native void fadeOut(int durationMs);
}
