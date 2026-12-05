import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Shared helpers: a silent, repeatable session and a throwaway save store. */
final class TestSupport {
    static final int W = 1000, H = 800;

    private TestSupport() {}

    /** Points {@link Save} at an empty test store, so tests never touch real progress. */
    static Save freshSave() {
        Preferences node = Preferences.userRoot().node("goatscape-test");
        try {
            node.clear();
        } catch (BackingStoreException e) {
            throw new RuntimeException(e);
        }
        Save.useStoreForTesting(node);
        return Save.get();
    }

    /** A session on the briefing card or the countdown, with sounds recorded into the list. */
    static GameSession newSession(boolean briefing, List<String> sounds, long seed) {
        GameSession s = new GameSession(Skin.CLASSIC, sounds::add, new Random(seed), freshSave(), briefing);
        s.resize(W, H);
        return s;
    }

    /** A session that has finished the countdown and is climbing. */
    static GameSession playing(List<String> sounds) {
        GameSession s = newSession(false, sounds, 42);
        for (int i = 0; i < 3 * GameSession.COUNTDOWN_STEP; i++) s.update();
        return s;
    }

    static GameSession playing() {
        return playing(new ArrayList<>());
    }

    /** A still rock centred on the goat. */
    static Rock rockOnGoat(GameSession s) {
        Player p = s.getPlayer();
        return new Rock(p.centerX() - 20, p.centerY() - 18, 40, 36, 0, 0);
    }

    /** A pickup placed right on the goat. */
    static <T extends Pickup> T onGoat(GameSession s, T pickup) {
        Player p = s.getPlayer();
        pickup.setPosition(p.centerX() - 18, p.centerY() - 18);
        return pickup;
    }
}
