import java.awt.Graphics2D;

/**
 * Holds a hazard that is about to drop. While the timer runs the hazard's own
 * warning sign flashes at the top of the cliff; when it runs out the session
 * launches the hazard.
 */
public class Warning {
    private final Hazard hazard;
    private double timer;

    public Warning(Hazard hazard) {
        this.hazard = hazard;
        this.timer = hazard.warningDelay();
    }

    /** Counts the timer down; slow motion slows it too. */
    public void tick(double worldSpeed) {
        timer -= worldSpeed;
    }

    public boolean isReady() {
        return timer <= 0;
    }

    public Hazard getHazard() {
        return hazard;
    }

    public void draw(Graphics2D g) {
        hazard.drawWarning(g, timer);
    }
}
