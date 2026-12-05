import java.awt.Rectangle;

/** Something the goat can run into. Each kind decides for itself what touching it does. */
public interface Collidable {

    Rectangle getBounds();

    /** True if this object overlaps the goat's body. */
    default boolean collidesWith(Rectangle playerBounds) {
        return getBounds().intersects(playerBounds);
    }

    /** Called once when the goat touches this object. */
    void onCollide(GameSession session);
}
