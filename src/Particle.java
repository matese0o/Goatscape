import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** A square pixel of dust, snow or sparkle, or a floating text label. */
public class Particle extends GameObject {
    private double vx, vy;
    private int life;
    private final int maxLife;
    private final int color;
    private final boolean gravity;
    private final String text;

    public Particle(double x, double y, double vx, double vy, int life, int color, int size, boolean gravity) {
        this(x, y, vx, vy, life, color, size, gravity, null);
    }

    private Particle(double x, double y, double vx, double vy, int life, int color, int size,
            boolean gravity, String text) {
        super(x, y, size, size);
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.maxLife = life;
        this.color = color;
        this.gravity = gravity;
        this.text = text;
    }

    /** Floating label such as "+250" that drifts up and fades. */
    public static Particle text(double x, double y, String text, int color) {
        return new Particle(x, y, 0, -1.2, 60, color, 0, false, text);
    }

    /** Drifts, falls if it has gravity, and removes itself when its life runs out. */
    @Override
    public void update(GameSession session, double ws) {
        moveBy(vx, vy);
        if (gravity) vy += 0.35;
        vx *= 0.97;
        if (--life <= 0) remove();
    }

    @Override
    public void draw(Graphics2D g, int tick) {
        Composite old = g.getComposite();
        float a = Math.min(1f, life / (float) Math.max(1, maxLife / 2));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, a)));
        if (text != null) {
            g.setFont(Fonts.get(30f));
            FontMetrics fm = g.getFontMetrics();
            MountainArt.drawShadowText(g, text, (int) getX() - fm.stringWidth(text) / 2, (int) getY(), new Color(color));
        } else {
            g.setColor(new Color(color));
            g.fillRect(MountainArt.snap((int) getX()), MountainArt.snap((int) getY()), getWidth(), getHeight());
        }
        g.setComposite(old);
    }
}
