import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** A crate with a random effect inside: about 60% good, 40% bad. */
public class MysteryCrate extends Pickup {
    /** Chance that the crate holds a good effect. */
    public static final double GOOD_CHANCE = 0.6;

    public static final BufferedImage IMAGE = MountainArt.sprite(new String[]{
        "KKKKKKKKK",
        "KLLLLLLLK",
        "KLBYYYBLK",
        "KLBBBYBLK",
        "KLBBYYBLK",
        "KLBBYBBLK",
        "KLBBBBBLK",
        "KLBBYBBLK",
        "KKKKKKKKK",
    }, "KLBY", 0x3a2410, 0xd9a15b, 0xa8744a, 0xffd23f);

    public MysteryCrate(double x, double y) {
        super(x, y);
    }

    @Override
    public BufferedImage image() {
        return IMAGE;
    }

    @Override
    protected void apply(GameSession session) {
        CrateEffect effect = roll(session);
        Player player = session.getPlayer();
        switch (effect) {
            case EXTRA_HEART -> player.addLife();
            case FREE_HELMET -> player.giveHelmet();
            default -> session.startCrateEffect(effect);
        }
        if (!effect.good) session.sound("bounce");
        session.floatText(labelX(), getY(), effect.label + "!", effect.color);
    }

    /** Picks an effect, skipping ones that would do nothing right now. */
    static CrateEffect roll(GameSession session) {
        boolean good = session.random().nextDouble() < GOOD_CHANCE;
        Player player = session.getPlayer();
        List<CrateEffect> pool = new ArrayList<>();
        for (CrateEffect e : CrateEffect.values()) {
            if (e.good != good) continue;
            if (e == CrateEffect.EXTRA_HEART && player.getLives() >= Player.MAX_LIVES) continue;
            if (e == CrateEffect.FREE_HELMET && player.hasHelmet()) continue;
            pool.add(e);
        }
        return pool.get(session.random().nextInt(pool.size()));
    }
}
