import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Base class for everything that lives on the cliff: the goat, hazards,
 * pickups, ice and particles.
 *
 * It keeps the position and size private (encapsulation) and leaves
 * {@link #update} and {@link #draw} abstract (abstraction), so the game loop
 * can update and draw every object the same way without knowing its exact
 * type (polymorphism).
 */
public abstract class GameObject {
    /**
     * How far the cliff scrolls down each frame at normal speed, in pixels.
     * Rocks fall faster than this (4.5 px and up), so they visibly fall past the wall.
     */
    public static final double SCROLL_SPEED = 2.5;

    private double x, y;
    private final int width, height;
    private boolean removed;

    protected GameObject(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** Advances the object by one frame. worldSpeed is 1 normally and 0.5 in slow motion. */
    public abstract void update(GameSession session, double worldSpeed);

    /** Draws the object. tick is the frame counter, for animation. */
    public abstract void draw(Graphics2D g, int tick);

    /** The area that counts for collisions. Subclasses may shrink it to fit their sprite. */
    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    protected void moveBy(double dx, double dy) {
        x += dx;
        y += dy;
    }

    /** Marks the object for removal; the session drops it at the end of the frame. */
    public void remove() {
        removed = true;
    }

    public boolean isRemoved() {
        return removed;
    }
}
