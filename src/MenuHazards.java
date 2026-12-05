import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Rocks dropping down the cliff behind the home screen, each announced by the
 * game's flashing warning sign first: a preview of what a run holds. It reuses
 * the game's own {@link HazardSpawner} factory, {@link Warning} and rock
 * sprites. Rocks fall in two lanes, left and right of the menu, so the
 * buttons never hide them.
 */
public class MenuHazards {
    /** Menu frames are about twice as long as game frames, so things move a bit further each one. */
    private static final double SPEED = 1.8;

    private final Random rand = new Random();
    private final HazardSpawner spawner = new HazardSpawner(rand);
    private final List<Warning> warnings = new ArrayList<>();
    private final List<Rock> rocks = new ArrayList<>();
    private int next = 20;

    /** Advances one menu frame. Rocks fall in the lanes leftMin..leftMax and rightMin..rightMax (screen px). */
    public void update(int leftMin, int leftMax, int rightMin, int rightMax, int height) {
        for (Iterator<Warning> it = warnings.iterator(); it.hasNext();) {
            Warning w = it.next();
            w.tick(SPEED);
            if (w.isReady()) {
                it.remove();
                if (w.getHazard() instanceof Rock) rocks.add((Rock) w.getHazard());
            }
        }
        for (Rock r : rocks) r.setPosition(r.getX(), r.getY() + r.getSpeed() * SPEED);
        rocks.removeIf(r -> r.getY() > height);

        if (--next > 0) return;
        next = 14 + rand.nextInt(22);
        boolean leftWide = leftMax - leftMin >= 70, rightWide = rightMax - rightMin >= 70;
        if (!leftWide && !rightWide) return;
        boolean left = leftWide && (!rightWide || rand.nextBoolean());
        int minX = left ? leftMin : rightMin, maxX = left ? leftMax : rightMax;
        Rock rock = rand.nextInt(7) == 0
                ? new Boulder(minX + rand.nextInt(Math.max(1, maxX - minX - 88)), -84, 88, 80,
                        HazardSpawner.fallSpeed(0) * Boulder.SPEED_FACTOR, 0)
                : spawner.createRock(rand.nextInt(100), minX, maxX, false, false);
        warnings.add(new Warning(rock));
    }

    public void draw(Graphics2D g, int tick) {
        for (Rock r : rocks) r.draw(g, tick);
        for (Warning w : warnings) w.draw(g);
    }
}
