import java.awt.Graphics2D;

/**
 * Something that hurts the goat. Every hazard is announced by a {@link Warning}
 * first; each kind draws its own warning sign and makes its own entrance.
 */
public abstract class Hazard extends GameObject implements Collidable {

    protected Hazard(double x, double y, int width, int height) {
        super(x, y, width, height);
    }

    /** How many frames the warning shows before this hazard drops. */
    public abstract int warningDelay();

    /** Draws the warning sign for this hazard. timeLeft counts down to the drop. */
    public abstract void drawWarning(Graphics2D g, double timeLeft);

    /** Called once when the warning runs out and the hazard enters the cliff. */
    public abstract void onLaunch(GameSession session);

    /** Called each frame the goat is not hit by this hazard; rocks use it for the CLUTCH bonus. */
    public void checkNearMiss(GameSession session, java.awt.Rectangle playerBody) {
    }
}
