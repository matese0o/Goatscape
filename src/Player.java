import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * The goat. It owns its own movement, hearts, helmet, dash and
 * invincibility; other classes change them only through its methods.
 */
public class Player extends GameObject {
    public static final int WIDTH = MountainArt.goatWidth(MountainArt.P);
    public static final int HEIGHT = MountainArt.goatHeight(MountainArt.P);
    public static final int MAX_LIVES = 3;

    public static final int DASH_FRAMES = 8;
    public static final int DASH_COOLDOWN = 90;
    /** Invincible frames after losing a heart, and after a helmet blocks a hit. */
    public static final int HIT_INVULN = 130;
    public static final int HELMET_INVULN = 60;

    private static final double WALK_SPEED = 8;
    private static final double BOOST_SPEED = 12;
    private static final double DASH_SPEED = 22;
    private static final double ICE_MAX_SPEED = 11;

    /** What happened when something hit the goat. */
    public enum HitResult { BLOCKED_BY_HELMET, LOST_HEART, OUT_OF_HEARTS }

    private final Skin skin;
    /** Velocity, used for sliding on ice and for dashing. */
    private double vx, vy;
    private boolean facingLeft;
    private boolean moving;
    private int animTick;
    private int hoofTick;
    private int lastIx;
    /** Dust colours kicked up from the cliff. */
    private static final int[] DUST = {0x8a6a4a, 0xa8744a, 0xd3b48c};

    private int lives = MAX_LIVES;
    private boolean helmet;
    private int invuln;
    private int dashTime, dashCooldown;
    private int dashDx, dashDy;

    public Player(double x, double y, Skin skin) {
        super(x, y, WIDTH, HEIGHT);
        this.skin = skin;
    }

    // ------------------------------------------------------------- movement

    /** Moves the goat from the session's input, then keeps it on the cliff. */
    @Override
    public void update(GameSession session, double ws) {
        int ix = session.inputX();
        int iy = session.inputY();
        if (session.hasEffect(CrateEffect.REVERSED)) { ix = -ix; iy = -iy; }
        boolean ice = session.isOnIce();
        boolean wasDashing = dashTime > 0;
        boolean boosted = session.hasEffect(CrateEffect.SPEED_BOOST);

        move(ix, iy, ice, boosted ? BOOST_SPEED : WALK_SPEED);
        clampTo(session.left(), session.right(), session.height());

        // Trails: white streak while dashing, ice spray while sliding, green dust when boosted.
        if (wasDashing) {
            session.addParticle(new Particle(centerX(), centerY(), 0, 0, 14, 0xffffff, 8, false));
        } else if (ice && session.tick() % 6 == 0 && (Math.abs(vx) > 2 || Math.abs(vy) > 2)) {
            session.addParticle(new Particle(centerX(), getY() + HEIGHT, 0, -0.5, 18, 0xd6f1fb, 4, false));
        }
        if (boosted && (ix != 0 || iy != 0) && session.tick() % 3 == 0) {
            session.addParticle(new Particle(centerX(), getY() + HEIGHT, 0, 0, 14, 0x6cc24a, 8, false));
        }

        // Dust: a puff when the goat turns or skids out of a dash, a little on each step.
        double feetY = getY() + HEIGHT - MountainArt.P;
        if (!ice && ((ix != 0 && ix == -lastIx) || (wasDashing && dashTime == 0))) {
            session.burst(centerX(), feetY, DUST, 6, 2);
        }
        if (ix != 0) lastIx = ix;

        if ((ix != 0 || iy != 0) && dashTime == 0 && !ice) {
            if (hoofTick++ % 12 == 0) {
                session.sound("hoof");
                session.addParticle(new Particle(centerX() - ix * WIDTH / 3.0, feetY, -ix * 0.8, -0.6,
                        16, DUST[2], 4, false));
            }
        } else {
            hoofTick = 0;
        }
    }

    /**
     * One frame of movement. ix and iy are -1, 0 or 1. On ice the input only
     * nudges the goat and it keeps sliding; a dash overrides the input.
     */
    public void move(int ix, int iy, boolean onIce, double speed) {
        if (dashTime > 0) {
            dashTime--;
            vx = dashDx * DASH_SPEED;
            vy = dashDy * DASH_SPEED;
        } else if (onIce) {
            vx = Math.max(-ICE_MAX_SPEED, Math.min(ICE_MAX_SPEED, vx * 0.95 + ix * 0.7));
            vy = Math.max(-ICE_MAX_SPEED, Math.min(ICE_MAX_SPEED, vy * 0.95 + iy * 0.7));
        } else {
            vx = ix * speed;
            vy = iy * speed;
        }
        moveBy(vx, vy);
        if (dashTime > 0) facingLeft = dashDx < 0 || (dashDx == 0 && facingLeft);
        else if (ix != 0) facingLeft = ix < 0;
        moving = ix != 0 || iy != 0 || dashTime > 0;
        animTick = moving ? animTick + 1 : 0;
    }

    /** Keeps the goat inside the cliff, stopping any slide into an edge. */
    public void clampTo(int left, int right, int bottom) {
        if (getX() < left) { setPosition(left, getY()); vx = 0; }
        if (getX() > right - WIDTH) { setPosition(right - WIDTH, getY()); vx = 0; }
        if (getY() < 0) { setPosition(getX(), 0); vy = 0; }
        if (getY() > bottom - HEIGHT) { setPosition(getX(), bottom - HEIGHT); vy = 0; }
    }

    // ----------------------------------------------------------------- dash

    /**
     * Starts a dash in the given direction (or the way the goat faces, if none).
     * Returns false if a dash is running or still on cooldown.
     */
    public boolean startDash(int dx, int dy) {
        if (dashTime > 0 || dashCooldown > 0) return false;
        if (dx == 0 && dy == 0) dx = facingLeft ? -1 : 1;
        dashDx = dx;
        dashDy = dy;
        dashTime = DASH_FRAMES;
        dashCooldown = DASH_COOLDOWN;
        return true;
    }

    public boolean isDashing() {
        return dashTime > 0;
    }

    /** 0 just after a dash, 1 when the next dash is ready. */
    public double dashReadiness() {
        return 1 - dashCooldown / (double) DASH_COOLDOWN;
    }

    // --------------------------------------------------------- hearts & hits

    /** Rocks can't hurt the goat while it is dashing or flickering after a hit. */
    public boolean isInvulnerable() {
        return invuln > 0 || dashTime > 0;
    }

    /** The helmet takes the hit if there is one; otherwise a heart is lost. */
    public HitResult takeHit() {
        if (helmet) {
            helmet = false;
            invuln = HELMET_INVULN;
            return HitResult.BLOCKED_BY_HELMET;
        }
        lives--;
        if (lives <= 0) return HitResult.OUT_OF_HEARTS;
        invuln = HIT_INVULN;
        return HitResult.LOST_HEART;
    }

    /** Counts down invincibility and the dash cooldown; called once a frame. */
    public void tickTimers() {
        if (invuln > 0) invuln--;
        if (dashCooldown > 0) dashCooldown--;
    }

    public int getLives() {
        return lives;
    }

    /** Adds a heart, up to {@link #MAX_LIVES}. */
    public void addLife() {
        lives = Math.min(MAX_LIVES, lives + 1);
    }

    public boolean hasHelmet() {
        return helmet;
    }

    public void giveHelmet() {
        helmet = true;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public double getVx() {
        return vx;
    }

    public double getVy() {
        return vy;
    }

    public int centerX() {
        return (int) getX() + WIDTH / 2;
    }

    public int centerY() {
        return (int) getY() + HEIGHT / 2;
    }

    /** The torso and legs only, so horns and beard brushing a rock don't count. */
    @Override
    public Rectangle getBounds() {
        int p = MountainArt.P;
        return new Rectangle((int) getX() + 5 * p, (int) getY() + 6 * p, 18 * p, 11 * p);
    }

    // --------------------------------------------------------------- drawing

    @Override
    public void draw(Graphics2D g, int tick) {
        if (dashTime > 0) {
            // Faded after-images behind the goat so the dash is easy to see.
            Composite old = g.getComposite();
            for (int k = 3; k >= 1; k--) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.40f - k * 0.09f));
                drawGoat(g, getX() - dashDx * k * 18, getY() - dashDy * k * 18);
            }
            g.setComposite(old);
        }
        boolean flicker = invuln > 0 && dashTime == 0 && (invuln / 4) % 2 == 0;
        if (!flicker) drawGoat(g, getX(), getY());
        if (helmet) drawShieldRing(g, tick);
    }

    /** Alternates leg frames while moving, with a one-pixel bob on the stride. */
    private void drawGoat(Graphics2D g, double x, double y) {
        int frame = (animTick / 6) % 2;
        int bob = frame == 1 ? MountainArt.P : 0;
        MountainArt.drawGoat(g, MountainArt.snap((int) x), MountainArt.snap((int) y) - bob,
                facingLeft, MountainArt.P, frame, skin);
    }

    /** A golden ring around the goat while it wears a helmet. */
    private void drawShieldRing(Graphics2D g, int tick) {
        int s = MountainArt.P;
        int cx = MountainArt.snap(centerX());
        int cy = MountainArt.snap(centerY());
        int r = WIDTH / 2 + 3 * s;
        float pulse = 0.45f + 0.2f * (float) Math.sin(tick / 5.0);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulse));
        g.setColor(new Color(0xffd23f));
        for (int a = 0; a < 360; a += 6) {
            int px = MountainArt.snap(cx + (int) (Math.cos(Math.toRadians(a)) * r));
            int py = MountainArt.snap(cy + (int) (Math.sin(Math.toRadians(a)) * r * 0.75));
            g.fillRect(px, py, s, s);
        }
        g.setComposite(old);
    }
}
