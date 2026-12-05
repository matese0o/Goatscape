import java.awt.image.BufferedImage;

/** A climbing helmet that blocks the next hit. */
public class Helmet extends Pickup {

    public static final BufferedImage IMAGE = MountainArt.sprite(new String[]{
        "...KKKK...",
        "..KYYYYK..",
        ".KYWYYYYK.",
        ".KYWYYYYK.",
        ".KYYYYYYK.",
        "KKKKKKKKKK",
        "KOOOOOOOOK",
        ".KKKKKKKK.",
    }, "KYWO", 0x5a3a10, 0xffc93c, 0xfff3b0, 0xe0952a);

    public Helmet(double x, double y) {
        super(x, y);
    }

    @Override
    public BufferedImage image() {
        return IMAGE;
    }

    @Override
    protected void apply(GameSession session) {
        session.getPlayer().giveHelmet();
        session.floatText(labelX(), getY(), "HELMET!", 0xffc93c);
    }
}
