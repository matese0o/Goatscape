import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * A collectible on the cliff face. Collecting one always plays a chime and a
 * sparkle; what it then does is up to each subclass ({@link #apply}).
 */
public abstract class Pickup extends GameObject implements Collidable {
    private static final int SIZE = 36;

    protected Pickup(double x, double y) {
        super(x, y, SIZE, SIZE);
    }

    /** The pixel-art sprite for this pickup. */
    public abstract BufferedImage image();

    /** The pickup's effect on the run. */
    protected abstract void apply(GameSession session);

    /** Where floating text about this pickup appears. */
    protected int labelX() {
        return (int) getX() + SIZE / 2;
    }

    /** Template method: shared feedback, then the subclass's own effect. */
    @Override
    public final void onCollide(GameSession session) {
        remove();
        session.sound("pickup");
        session.burst(labelX(), getY() + SIZE / 2.0, new int[]{0xffffff, 0xffd23f, 0xfff6c4}, 14, 4);
        apply(session);
    }

    /** Pickups ride down with the cliff. */
    @Override
    public void update(GameSession session, double ws) {
        moveBy(0, SCROLL_SPEED * ws);
    }

    /** A little larger than the sprite, so pickups are easy to grab. */
    @Override
    public Rectangle getBounds() {
        return new Rectangle((int) getX() - 6, (int) getY() - 6, 48, 48);
    }

    @Override
    public void draw(Graphics2D g, int tick) {
        BufferedImage img = image();
        int s = MountainArt.P;
        int bob = ((tick / 10) % 2) * s;
        int dx = MountainArt.snap((int) getX());
        int dy = MountainArt.snap((int) getY()) - bob;
        // Soft glow so pickups read clearly against the rock.
        Composite old = g.getComposite();
        float pulse = 0.25f + 0.15f * (float) Math.sin(tick / 6.0);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulse));
        g.setColor(new Color(0xfff6c4));
        int pw = img.getWidth() * s, ph = img.getHeight() * s;
        g.fillRect(dx - 2 * s, dy - s, pw + 4 * s, ph + 2 * s);
        g.fillRect(dx - s, dy - 2 * s, pw + 2 * s, ph + 4 * s);
        g.setComposite(old);
        MountainArt.drawSprite(g, img, dx, dy, s);
    }
}
