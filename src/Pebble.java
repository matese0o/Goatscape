/** A small, fast rock with a short warning. */
public class Pebble extends Rock {
    /** Pebbles fall this much faster than a regular rock. */
    public static final double SPEED_FACTOR = 1.45;

    public Pebble(double x, double y, int width, int height, double speed) {
        super(x, y, width, height, speed, 0);
    }

    @Override
    public int warningDelay() {
        return 45;
    }
}
