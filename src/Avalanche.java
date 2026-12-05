import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A wall of snow sliding down the whole cliff, except for one safe gap. */
public class Avalanche extends Hazard {
    public static final int HEIGHT = 84;

    private final double speed;
    private final int gapX, gapW;

    /** @param left left edge of the cliff; right right edge; gapX and gapW the safe gap */
    public Avalanche(int left, int right, int gapX, int gapW, double speed) {
        super(left, -HEIGHT, right - left, HEIGHT);
        this.gapX = gapX;
        this.gapW = gapW;
        this.speed = speed;
    }

    private int left() {
        return (int) getX();
    }

    private int right() {
        return (int) getX() + getWidth();
    }

    public int getGapX() {
        return gapX;
    }

    public int getGapWidth() {
        return gapW;
    }

    @Override
    public int warningDelay() {
        return 130;
    }

    @Override
    public void update(GameSession session, double ws) {
        moveBy(0, speed * ws);
        // Snow spraying off the bottom edge, but not in the gap.
        if (session.tick() % 2 == 0) {
            int x = left() + session.random().nextInt(Math.max(1, getWidth()));
            if (x < gapX || x > gapX + gapW) {
                session.addParticle(new Particle(x, getY() + HEIGHT, session.random().nextDouble() * 2 - 1,
                        session.random().nextDouble() * 2, 30, 0xffffff, 4, true));
            }
        }
    }

    @Override
    public void onLaunch(GameSession session) {
        session.sound("avalanche");
        session.shake(12);
    }

    /** Only the two snow walls hit; the gap between them is safe. */
    @Override
    public boolean collidesWith(Rectangle r) {
        int top = (int) getY() + 16;
        int h = HEIGHT - 24;
        return r.intersects(new Rectangle(left(), top, gapX - left(), h))
                || r.intersects(new Rectangle(gapX + gapW, top, right() - gapX - gapW, h));
    }

    /** The goat is buried for a moment, but the avalanche keeps going. */
    @Override
    public void onCollide(GameSession session) {
        Player p = session.getPlayer();
        session.burst(p.centerX(), p.centerY(), new int[]{0xffffff, 0xe6eef7}, 20, 6);
        session.hurtPlayer();
    }

    /** A red band across the cliff with the safe gap in green. */
    @Override
    public void drawWarning(Graphics2D g, double timeLeft) {
        int s = MountainArt.P;
        int left = left(), right = right();
        boolean on = ((int) timeLeft / 5) % 2 == 0;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, on ? 0.45f : 0.25f));
        g.setColor(new Color(0xe8414f));
        g.fillRect(left, 0, gapX - left, 22 * s);
        g.fillRect(gapX + gapW, 0, right - gapX - gapW, 22 * s);
        g.setColor(new Color(0x5fd36a));
        g.fillRect(gapX, 0, gapW, 22 * s);
        g.setComposite(old);
        g.setFont(Fonts.get(40f));
        FontMetrics fm = g.getFontMetrics();
        String t = "AVALANCHE!  FIND THE GAP";
        if (on) MountainArt.drawShadowText(g, t, (left + right - fm.stringWidth(t)) / 2, 15 * s, Color.WHITE);
        // Arrows pointing into the safe gap.
        g.setColor(new Color(0x2e8b3a));
        int cx = MountainArt.snap(gapX + gapW / 2);
        for (int i = 0; i < 4; i++) g.fillRect(cx - (4 - i) * s, (17 + i) * s, (8 - 2 * i) * s, s);
    }

    @Override
    public void draw(Graphics2D g, int tick) {
        drawSide(g, left(), gapX, tick);
        drawSide(g, gapX + gapW, right(), tick);
    }

    private void drawSide(Graphics2D g, int from, int to, int tick) {
        int s = MountainArt.P;
        int top = MountainArt.snap((int) getY());
        for (int x = MountainArt.snap(from); x < to; x += s) {
            int col = x / s;
            // Lumpy, churning top and bottom edges.
            int lump = (MountainArt.hash(col, tick / 4) % 3 + MountainArt.hash(col / 3, 5) % 4) * s;
            int bottomLump = (MountainArt.hash(col, 9) % 3) * s;
            int y0 = top + lump;
            int y1 = top + HEIGHT - bottomLump;
            g.setColor(new Color(0x7f9fbf));
            g.fillRect(x, y0, s, s);
            g.setColor(new Color(0xffffff));
            g.fillRect(x, y0 + s, s, 3 * s);
            g.setColor(new Color(0xe6eef7));
            g.fillRect(x, y0 + 4 * s, s, Math.max(0, y1 - y0 - 8 * s));
            g.setColor(new Color(0xbfd2e6));
            g.fillRect(x, y1 - 4 * s, s, 3 * s);
            g.setColor(new Color(0x8eaccb));
            g.fillRect(x, y1 - s, s, s);
            // Snowball speckles.
            if (MountainArt.hash(col, tick / 3) % 7 == 0) {
                g.setColor(new Color(0xc9d9ea));
                g.fillRect(x, y0 + 8 * s + (MountainArt.hash(col, 2) % 6) * s, s, s);
            }
        }
    }
}
