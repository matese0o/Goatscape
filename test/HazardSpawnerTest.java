import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The hazard and pickup factory. */
class HazardSpawnerTest {
    private static final int LEFT = 100, RIGHT = 700;
    private final HazardSpawner spawner = new HazardSpawner(new Random(3));

    @Test
    @DisplayName("Rocks fall faster higher up, up to a limit")
    void fallSpeedRisesThenCaps() {
        assertTrue(HazardSpawner.fallSpeed(300) > HazardSpawner.fallSpeed(0));
        assertEquals(HazardSpawner.fallSpeed(600), HazardSpawner.fallSpeed(5000), 1e-9);
    }

    @Test
    @DisplayName("No boulders below 120 m")
    void noBouldersLow() {
        for (int i = 0; i < 1000; i++) {
            assertFalse(spawner.createRock(50, LEFT, RIGHT, false, false) instanceof Boulder);
        }
    }

    @Test
    @DisplayName("Higher up, the factory makes all three kinds of rock")
    void allKindsHigh() {
        boolean pebble = false, rock = false, boulder = false;
        for (int i = 0; i < 1000; i++) {
            Rock r = spawner.createRock(500, LEFT, RIGHT, false, false);
            if (r instanceof Boulder) boulder = true;
            else if (r instanceof Pebble) pebble = true;
            else rock = true;
        }
        assertTrue(pebble && rock && boulder);
    }

    @Test
    @DisplayName("Every rock starts above the cliff and inside its edges")
    void rocksInsideCliff() {
        for (int i = 0; i < 1000; i++) {
            Rock r = spawner.createRock(500, LEFT, RIGHT, i % 2 == 0, false);
            assertTrue(r.getX() >= LEFT && r.getX() + r.getWidth() <= RIGHT);
            assertTrue(r.getY() < 0);
        }
    }

    @Test
    @DisplayName("Pebbles fall faster than rocks, boulders slower")
    void speedsByKind() {
        double base = HazardSpawner.fallSpeed(500);
        for (int i = 0; i < 500; i++) {
            Rock r = spawner.createRock(500, LEFT, RIGHT, false, false);
            double expected = r instanceof Pebble ? base * Pebble.SPEED_FACTOR
                    : r instanceof Boulder ? base * Boulder.SPEED_FACTOR : base;
            assertEquals(expected, r.getSpeed(), 1e-9);
        }
    }

    @Test
    @DisplayName("FASTER ROCKS makes rocks 40% faster")
    void fasterRocks() {
        Rock r = new HazardSpawner(new Random(9)).createRock(0, LEFT, RIGHT, false, true);
        Rock same = new HazardSpawner(new Random(9)).createRock(0, LEFT, RIGHT, false, false);
        assertEquals(same.getSpeed() * 1.4, r.getSpeed(), 1e-9);
    }

    @Test
    @DisplayName("Never a helmet for a goat already wearing one")
    void noSecondHelmet() {
        for (int i = 0; i < 1000; i++) {
            assertFalse(spawner.createPickup(true, 200) instanceof Helmet);
        }
    }

    @Test
    @DisplayName("The avalanche's gap fits inside the cliff")
    void avalancheGapInside() {
        for (int i = 0; i < 200; i++) {
            Avalanche a = spawner.createAvalanche(400, LEFT, RIGHT);
            assertTrue(a.getGapX() >= LEFT - MountainArt.P);
            assertTrue(a.getGapX() + a.getGapWidth() <= RIGHT);
        }
    }
}
