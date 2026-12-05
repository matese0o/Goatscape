import java.util.prefs.Preferences;

/**
 * Saved progress and settings, kept between launches with Java Preferences
 * (a plist on macOS, the registry on Windows).
 *
 * Singleton: the whole game shares one instance, from {@link #get()}.
 */
public final class Save {
    private static Save instance;

    private final Preferences prefs;

    private Save(Preferences prefs) {
        this.prefs = prefs;
    }

    /** The one shared instance. */
    public static synchronized Save get() {
        if (instance == null) instance = new Save(Preferences.userRoot().node("goatscape"));
        return instance;
    }

    /** Points the game at a separate store, so tests never touch real progress. */
    static synchronized void useStoreForTesting(Preferences node) {
        instance = new Save(node);
    }

    public int bestScore() {
        return prefs.getInt("bestScore", 0);
    }

    public int bestAltitude() {
        return prefs.getInt("bestAltitude", 0);
    }

    public int runs() {
        return prefs.getInt("runs", 0);
    }

    /** Edelweiss collected over all runs. */
    public int totalEdelweiss() {
        return prefs.getInt("totalEdelweiss", 0);
    }

    /** Dashes over all runs. */
    public int totalDashes() {
        return prefs.getInt("totalDashes", 0);
    }

    /** Mountain Roars survived over all runs. */
    public int roarsSurvived() {
        return prefs.getInt("roarsSurvived", 0);
    }

    /** Records a finished run, keeping the best score and altitude. */
    public void recordRun(int score, int altitude) {
        recordRun(score, altitude, 0, 0, 0);
    }

    /** Records a finished run with its counts toward the skin goals. */
    public void recordRun(int score, int altitude, int edelweiss, int dashes, int roars) {
        if (score > bestScore()) prefs.putInt("bestScore", score);
        if (altitude > bestAltitude()) prefs.putInt("bestAltitude", altitude);
        prefs.putInt("runs", runs() + 1);
        prefs.putInt("totalEdelweiss", totalEdelweiss() + edelweiss);
        prefs.putInt("totalDashes", totalDashes() + dashes);
        prefs.putInt("roarsSurvived", roarsSurvived() + roars);
        flush();
    }

    /** Music volume, 0 (off) to 10. */
    public int musicLevel() {
        return prefs.getInt("musicLevel", 7);
    }

    public void setMusicLevel(int level) {
        prefs.putInt("musicLevel", Math.max(0, Math.min(10, level)));
        flush();
    }

    /** Sound-effect volume, 0 (off) to 10. */
    public int sfxLevel() {
        return prefs.getInt("sfxLevel", 8);
    }

    public void setSfxLevel(int level) {
        prefs.putInt("sfxLevel", Math.max(0, Math.min(10, level)));
        flush();
    }

    /** The chosen goat skin, falling back to CLASSIC if it is not unlocked. */
    public Skin skin() {
        try {
            Skin s = Skin.valueOf(prefs.get("skin", Skin.CLASSIC.name()));
            return s.unlocked() ? s : Skin.CLASSIC;
        } catch (IllegalArgumentException e) {
            return Skin.CLASSIC;
        }
    }

    public void setSkin(Skin skin) {
        prefs.put("skin", skin.name());
        flush();
    }

    /** Clears best scores, run count and unlocked skins; keeps volume settings. */
    public void resetProgress() {
        prefs.remove("bestScore");
        prefs.remove("bestAltitude");
        prefs.remove("runs");
        prefs.remove("totalEdelweiss");
        prefs.remove("totalDashes");
        prefs.remove("roarsSurvived");
        prefs.remove("skin");
        flush();
    }

    private void flush() {
        try {
            prefs.flush();
        } catch (Exception e) {
            // Saving is best effort; the game still works without it.
        }
    }
}
