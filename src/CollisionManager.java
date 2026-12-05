import java.awt.Rectangle;

/**
 * Checks the goat against everything it can touch. It only asks each object
 * {@link Collidable#collidesWith} and then {@link Collidable#onCollide}: what
 * the touch does is up to the object itself.
 */
public class CollisionManager {

    public void check(GameSession session) {
        Player player = session.getPlayer();
        Rectangle body = player.getBounds();

        // At most one hit per frame, and none while dashing or flickering.
        if (!player.isInvulnerable()) {
            for (Hazard h : session.getHazards()) {
                if (!h.isRemoved() && h.collidesWith(body)) {
                    h.onCollide(session);
                    break;
                }
            }
        }
        if (session.getState() == GameState.GAME_OVER) return;

        // Close calls with rocks that didn't hit.
        for (Hazard h : session.getHazards()) {
            if (!h.isRemoved()) h.checkNearMiss(session, body);
        }

        for (Pickup p : session.getPickups()) {
            if (!p.isRemoved() && p.collidesWith(body)) p.onCollide(session);
        }
    }
}
