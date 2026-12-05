/** A huge, slower rock that rolls sideways and bounces off the cliff edges. */
public class Boulder extends Rock {
    /** Boulders fall this fraction of a regular rock's speed. */
    public static final double SPEED_FACTOR = 0.8;

    public Boulder(double x, double y, int width, int height, double speed, double vx) {
        super(x, y, width, height, speed, vx);
    }

    @Override
    public int warningDelay() {
        return 70;
    }

    /** A boulder always rumbles, even if another rock just did. */
    @Override
    public void onLaunch(GameSession session) {
        session.rumble(true);
    }
}
