import java.awt.image.BufferedImage;

/** Slows the whole mountain down for a few seconds. */
public class Hourglass extends Pickup {

    public static final BufferedImage IMAGE = MountainArt.sprite(new String[]{
        "KKKKKKK",
        "KWCCCWK",
        ".KCCCK.",
        "..KCK..",
        "...K...",
        "..KSK..",
        ".KWSWK.",
        "KWSSSWK",
        "KKKKKKK",
    }, "KWCS", 0x1d3550, 0xd8f1ff, 0x7fd3ff, 0x3a9ad9);

    public Hourglass(double x, double y) {
        super(x, y);
    }

    @Override
    public BufferedImage image() {
        return IMAGE;
    }

    @Override
    protected void apply(GameSession session) {
        session.startSlowMotion();
        session.floatText(labelX(), getY(), "SLOW-MO!", 0x7fd3ff);
    }
}
