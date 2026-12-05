import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Skin unlock goals and the skins that use them. */
class UnlockGoalTest {
    private Save save;

    @BeforeEach
    void setUp() {
        save = TestSupport.freshSave();
    }

    @Test
    @DisplayName("Each kind of goal counts its own saved number (polymorphism)")
    void goalsCountDifferentThings() {
        UnlockGoal altitude = new AltitudeGoal(100);
        UnlockGoal runs = new RunsGoal(2);
        UnlockGoal flowers = new EdelweissGoal(5);
        UnlockGoal dashes = new DashGoal(10);
        UnlockGoal roars = new RoarGoal(1);
        for (UnlockGoal g : new UnlockGoal[]{altitude, runs, flowers, dashes, roars}) assertFalse(g.isMet(save));

        save.recordRun(500, 120, 3, 10, 0);
        assertTrue(altitude.isMet(save));
        assertFalse(runs.isMet(save));
        assertEquals(0.6, flowers.progress(save), 1e-9);
        assertTrue(dashes.isMet(save));
        assertFalse(roars.isMet(save));

        save.recordRun(100, 20, 2, 0, 1);
        assertTrue(runs.isMet(save));
        assertTrue(flowers.isMet(save));
        assertTrue(roars.isMet(save));
    }

    @Test
    @DisplayName("Progress never goes past 100%")
    void progressCapped() {
        save.recordRun(0, 0, 0, 500, 0);
        DashGoal goal = new DashGoal(100);
        assertEquals(1.0, goal.progress(save), 1e-9);
        assertEquals("100 / 100", goal.progressText(save));
    }

    @Test
    @DisplayName("Goals describe themselves for the home screen")
    void descriptions() {
        assertEquals("REACH 250 m", new AltitudeGoal(250).describe());
        assertEquals("PLAY 10 RUNS", new RunsGoal(10).describe());
        assertEquals("COLLECT 25 EDELWEISS", new EdelweissGoal(25).describe());
        assertEquals("DASH 100 TIMES", new DashGoal(100).describe());
        assertEquals("SURVIVE A MOUNTAIN ROAR", new RoarGoal(1).describe());
    }

    @Test
    @DisplayName("Only CLASSIC is unlocked on a fresh save")
    void freshSaveHasOnlyClassic() {
        for (Skin s : Skin.values()) assertEquals(s == Skin.CLASSIC, s.unlocked(), s.name());
    }

    @Test
    @DisplayName("Skin names are unique, and Golden is now GOATED")
    void skinNames() {
        Set<String> labels = new HashSet<>();
        for (Skin s : Skin.values()) assertTrue(labels.add(s.label), s.label);
        assertEquals("GOATED", Skin.GOLDEN.label);
        assertEquals(8, Skin.values().length);
    }

    @Test
    @DisplayName("Every accessory pixel fits on the goat sprite")
    void accessoriesFit() {
        int w = MountainArt.goatWidth(1), h = MountainArt.goatHeight(1);
        for (Skin s : Skin.values()) {
            for (int[] p : s.accessory()) {
                assertTrue(p[0] >= 0 && p[0] < w && p[1] >= 0 && p[1] < h, s.name());
            }
        }
    }
}
