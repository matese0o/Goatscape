import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The mystery crate's random effects. */
class MysteryCrateTest {

    @Test
    @DisplayName("No extra heart at full hearts, no helmet when already wearing one")
    void skipsUselessEffects() {
        GameSession s = TestSupport.playing();
        s.getPlayer().giveHelmet();
        for (int i = 0; i < 500; i++) {
            CrateEffect e = MysteryCrate.roll(s);
            assertNotEquals(CrateEffect.EXTRA_HEART, e);
            assertNotEquals(CrateEffect.FREE_HELMET, e);
        }
    }

    @Test
    @DisplayName("Both good and bad effects come up")
    void goodAndBad() {
        GameSession s = TestSupport.playing();
        s.getPlayer().takeHit();
        Set<CrateEffect> seen = EnumSet.noneOf(CrateEffect.class);
        for (int i = 0; i < 2000; i++) seen.add(MysteryCrate.roll(s));
        assertEquals(EnumSet.allOf(CrateEffect.class), seen);
    }

    @Test
    @DisplayName("Timed effects run out")
    void timedEffectEnds() {
        GameSession s = TestSupport.playing();
        s.startCrateEffect(CrateEffect.SPEED_BOOST);
        assertTrue(s.hasEffect(CrateEffect.SPEED_BOOST));
        for (int i = 0; i < CrateEffect.SPEED_BOOST.frames; i++) s.update();
        assertNull(s.getCrateEffect());
    }
}
