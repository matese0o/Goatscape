import java.util.Random;

/**
 * Decides when and where new things appear on the cliff, and builds them
 * (Factory pattern): the session asks for "a rock for this altitude" and gets
 * back a {@link Pebble}, {@link Rock} or {@link Boulder} of the right size and
 * speed, without knowing which.
 */
public class HazardSpawner {
    /** Width of the climbable cliff in the original 700px window. */
    static final int BASE_PLAY_W = 476;
    /** Altitudes (m) where each hazard starts to appear. */
    static final int BOULDER_ALT = 120, AVALANCHE_ALT = 300, ICE_ALT = 80, CRATE_ALT = 40;

    private final Random rand;
    private int nextAvalanche = 500, nextPickup = 300, nextIce = 200, nextCrate = 600;

    public HazardSpawner(Random rand) {
        this.rand = rand;
    }

    /** Base fall speed in px per frame: rocks speed up as you climb, up to a limit. */
    public static double fallSpeed(int altitude) {
        return 4.5 + Math.min(6, altitude / 100.0);
    }

    /** Called once a frame while playing (except during the roar and the calm). */
    public void spawn(GameSession s, int alt, double ws) {
        int left = s.left(), right = s.right();
        double widthFactor = (right - left) / (double) BASE_PLAY_W;
        double ramp = 1 + Math.min(1.2, alt / 400.0); // up to 2.2x as many rocks
        if (rand.nextDouble() < widthFactor * ramp / 50.0 * ws) {
            Rock rock = createRock(alt, left, right,
                    s.hasEffect(CrateEffect.BIG_ROCKS), s.hasEffect(CrateEffect.FAST_ROCKS));
            if (s.hasRoomFor(rock)) s.addWarning(new Warning(rock));
        }

        if (alt >= AVALANCHE_ALT && rand.nextDouble() < ws && --nextAvalanche <= 0) {
            s.addWarning(new Warning(createAvalanche(alt, left, right)));
            nextAvalanche = 900 + rand.nextInt(600) - Math.min(300, alt / 4);
        }

        if (alt >= ICE_ALT && rand.nextDouble() < ws && --nextIce <= 0) {
            int w = 140 + rand.nextInt(120);
            int h = 60 + rand.nextInt(50);
            int x = left + rand.nextInt(Math.max(1, right - left - w));
            s.addIcePatch(new IcePatch(x, -h, w, h, rand));
            // Ice rides the slow cliff and stays on screen a while, so it comes along less often.
            nextIce = (s.getBiome() == 2 ? 280 : 640) + rand.nextInt(400);
        }

        if (rand.nextDouble() < ws && --nextPickup <= 0) {
            s.addPickup(createPickup(s.getPlayer().hasHelmet(), pickupX(left, right)));
            nextPickup = 300 + rand.nextInt(300);
        }

        if (alt >= CRATE_ALT && rand.nextDouble() < ws && --nextCrate <= 0) {
            s.addPickup(new MysteryCrate(pickupX(left, right), -40));
            nextCrate = 700 + rand.nextInt(400);
        }
    }

    /** Factory method: a pebble, rock or boulder for this altitude, just above the cliff. */
    public Rock createRock(int alt, int left, int right, boolean bigRocks, boolean fastRocks) {
        double r = rand.nextDouble();
        double fall = fallSpeed(alt) * (fastRocks ? 1.4 : 1);
        if (alt >= BOULDER_ALT && r < 0.10) {
            int w = 88 + rand.nextInt(24), h = 80 + rand.nextInt(20);
            double vx = (rand.nextBoolean() ? 1 : -1) * (2.5 + rand.nextDouble() * 1.5);
            return new Boulder(rockX(left, right, w), -h, w, h, fall * Boulder.SPEED_FACTOR, vx);
        }
        // Boulders are already huge, so BIGGER ROCKS only grows pebbles and rocks.
        double grow = bigRocks ? 1.4 : 1;
        if (r < 0.42) {
            int w = (int) ((24 + rand.nextInt(10)) * grow), h = (int) ((22 + rand.nextInt(8)) * grow);
            return new Pebble(rockX(left, right, w), -h, w, h, fall * Pebble.SPEED_FACTOR);
        }
        int w = (int) ((40 + rand.nextInt(36)) * grow), h = (int) ((36 + rand.nextInt(32)) * grow);
        return new Rock(rockX(left, right, w), -h, w, h, fall, 0);
    }

    /** A rock thrown during the mountain's roar: straight down, or diagonally from either edge. */
    public Rock createRoarRock(int alt, int left, int right) {
        int w = 30 + rand.nextInt(30);
        int h = 28 + rand.nextInt(26);
        int side = rand.nextInt(3); // 0 = from the left, 1 = from the right, 2 = straight down
        double vx = side == 0 ? 2 + rand.nextDouble() * 1.5 : side == 1 ? -(2 + rand.nextDouble() * 1.5) : 0;
        int x = side == 0 ? left : side == 1 ? right - w : rockX(left, right, w);
        return new Rock(x, -h, w, h, fallSpeed(alt) * 1.1, vx);
    }

    /** An avalanche across the cliff, with a gap three goats wide. */
    public Avalanche createAvalanche(int alt, int left, int right) {
        int gapW = Player.WIDTH * 3 + 40;
        int gapX = left + rand.nextInt(Math.max(1, right - left - gapW));
        return new Avalanche(left, right, MountainArt.snap(gapX), gapW, fallSpeed(alt) * 0.6);
    }

    /** Factory method: edelweiss most often, then a helmet (if the goat has none) or an hourglass. */
    public Pickup createPickup(boolean hasHelmet, int x) {
        double r = rand.nextDouble();
        if (r < 0.55) return new Edelweiss(x, -40);
        if (r < 0.78 && !hasHelmet) return new Helmet(x, -40);
        return new Hourglass(x, -40);
    }

    public int pickupX(int left, int right) {
        return left + 20 + rand.nextInt(Math.max(1, right - left - 80));
    }

    private int rockX(int left, int right, int w) {
        return left + rand.nextInt(Math.max(1, right - left - w));
    }
}
