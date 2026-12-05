import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Saved progress, settings and skin unlocks (uses a separate test store). */
class SaveTest {
    private Save save;

    @BeforeEach
    void setUp() {
        save = TestSupport.freshSave();
    }

    @Test
    @DisplayName("Save is a singleton")
    void singleton() {
        assertSame(Save.get(), Save.get());
    }

    @Test
    @DisplayName("Only better runs replace the best score and altitude")
    void keepsBest() {
        save.recordRun(500, 80);
        save.recordRun(300, 120);
        assertEquals(500, save.bestScore());
        assertEquals(120, save.bestAltitude());
        assertEquals(2, save.runs());
    }

    @Test
    @DisplayName("Volume levels stay between 0 and 10")
    void volumeClamped() {
        save.setMusicLevel(15);
        assertEquals(10, save.musicLevel());
        save.setSfxLevel(-3);
        assertEquals(0, save.sfxLevel());
    }

    @Test
    @DisplayName("Resetting progress keeps the volume settings")
    void resetKeepsVolume() {
        save.setMusicLevel(4);
        save.recordRun(900, 300);
        save.resetProgress();
        assertEquals(0, save.bestScore());
        assertEquals(0, save.runs());
        assertEquals(4, save.musicLevel());
    }

    @Test
    @DisplayName("Skins unlock at their altitude, and a locked skin falls back to CLASSIC")
    void skinUnlocks() {
        assertTrue(Skin.CLASSIC.unlocked());
        assertFalse(Skin.SCARF.unlocked());
        save.setSkin(Skin.SCARF);
        assertEquals(Skin.CLASSIC, save.skin());

        save.recordRun(1000, Skin.SCARF.unlockAltitude);
        assertTrue(Skin.SCARF.unlocked());
        assertFalse(Skin.SHADOW.unlocked());
        assertEquals(Skin.SCARF, save.skin());
    }
}
