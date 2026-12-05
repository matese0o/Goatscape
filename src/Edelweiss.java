import java.awt.image.BufferedImage;

/** A rare mountain flower worth bonus points. */
public class Edelweiss extends Pickup {
    public static final int POINTS = 250;

    public static final BufferedImage IMAGE = MountainArt.sprite(new String[]{
        "...KWK...",
        "..KWWWK..",
        "KWKWYWKWK",
        "KWWYYYWWK",
        ".KWYOYWK.",
        "KWWYYYWWK",
        "KWKWYWKWK",
        "..KWWWK..",
        "...KGK...",
    }, "KWYOG", 0x3b4a3a, 0xfdfdf4, 0xffd23f, 0xe09a1a, 0x4f8a3a);

    public Edelweiss(double x, double y) {
        super(x, y);
    }

    @Override
    public BufferedImage image() {
        return IMAGE;
    }

    /** +250 points, or +500 with the DOUBLE POINTS crate effect. */
    @Override
    protected void apply(GameSession session) {
        int pts = session.hasEffect(CrateEffect.DOUBLE_POINTS) ? 2 * POINTS : POINTS;
        session.addBonus(pts);
        session.countEdelweiss();
        session.floatText(labelX(), getY(), "+" + pts, 0xffd23f);
    }
}
