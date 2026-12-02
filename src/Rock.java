import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * A falling boulder, rendered as a small pixel-art sprite. Rocks use cool
 * slate colours, a thick dark outline and a drop shadow so they stand out
 * against the warm brown cliff.
 */
public class Rock {
    /** PEBBLE: small and fast. ROCK: the regular boulder. BOULDER: huge, slower, bounces off the cliff edges. */
    public enum Kind { PEBBLE, ROCK, BOULDER }

    public final Kind kind;
    public double x, y;
    /** Fall speed in px per frame. */
    public final double speed;
    /** Sideways speed; only boulders move sideways. */
    public double vx;
    public final int width;
    public final int height;
    private final BufferedImage sprite;
    private final BufferedImage shadow;
    /** Pre-rotated copies of the sprite and its shadow: a small sprite sheet used to make the rock spin. */
    private static final int FRAME_COUNT = 8;
    private final BufferedImage[] frames;
    private final BufferedImage[] shadowFrames;
    /** Which way a rock that falls straight down spins. */
    private final int spinDir;
    private static final Random RAND = new Random();

    private static final int OUTLINE = 0xff12151b;
    private static final int[][] TONES = {
        {0xffeef4f8, 0xffb4c3cf, 0xff7f91a1, 0xff52626f}, // slate
        {0xffe6eef6, 0xffa6b9cc, 0xff72889e, 0xff4a5b6d}, // blue slate
        {0xfff2f4f6, 0xffbcc4cc, 0xff87929c, 0xff5a646e}, // granite
    };

    public Rock(Kind kind, double x, double y, int width, int height, double speed, double vx) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.vx = vx;
        this.width = width;
        this.height = height;
        boolean[][] mask = buildMask(Math.max(4, width / MountainArt.P),
                Math.max(4, height / MountainArt.P));
        sprite = buildSprite(mask);
        shadow = buildShadow(mask);
        frames = buildFrames(sprite);
        shadowFrames = buildFrames(shadow);
        spinDir = RAND.nextBoolean() ? 1 : -1;
    }

    /** Lumpy ellipse with one empty pixel of padding all round for the outline. */
    private static boolean[][] buildMask(int w, int h) {
        float[] lumps = new float[8];
        for (int i = 0; i < lumps.length; i++) lumps[i] = 0.82f + RAND.nextFloat() * 0.18f;

        boolean[][] inside = new boolean[h + 2][w + 2];
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                float nx = (px + 0.5f - w / 2f) / (w / 2f);
                float ny = (py + 0.5f - h / 2f) / (h / 2f);
                double angle = Math.atan2(ny, nx) + Math.PI;
                int sector = (int) (angle / (2 * Math.PI) * lumps.length) % lumps.length;
                float r = lumps[sector];
                inside[py + 1][px + 1] = nx * nx + ny * ny <= r * r;
            }
        }
        return inside;
    }

    private static boolean in(boolean[][] m, int x, int y) {
        return y >= 0 && y < m.length && x >= 0 && x < m[0].length && m[y][x];
    }

    private static BufferedImage buildSprite(boolean[][] mask) {
        int h = mask.length;
        int w = mask[0].length;
        int[] tone = TONES[RAND.nextInt(TONES.length)];
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int crackY = h / 3 + RAND.nextInt(Math.max(1, h / 3));
        int crackX = w / 3 + RAND.nextInt(Math.max(1, w / 3));

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                boolean inside = mask[py][px];
                boolean touches = in(mask, px - 1, py) || in(mask, px + 1, py)
                        || in(mask, px, py - 1) || in(mask, px, py + 1);
                if (!inside) {
                    if (touches) img.setRGB(px, py, OUTLINE); // outer outline ring
                    continue;
                }
                boolean edge = !in(mask, px - 1, py) || !in(mask, px + 1, py)
                        || !in(mask, px, py - 1) || !in(mask, px, py + 1);
                float nx = (px + 0.5f - w / 2f) / (w / 2f);
                float ny = (py + 0.5f - h / 2f) / (h / 2f);
                float light = -nx * 0.6f - ny * 0.8f; // lit from the top-left
                int c;
                if (edge) c = light > 0 ? tone[0] : OUTLINE; // bright top rim, thick dark base
                else if (light > 0.45f) c = tone[0];
                else if (light > -0.05f) c = tone[1];
                else if (light > -0.5f) c = tone[2];
                else c = tone[3];
                int k = px - crackX;
                if (k >= 0 && k < w / 4 && py == crackY + k / 2) c = tone[3];
                img.setRGB(px, py, c);
            }
        }
        return img;
    }

    private static BufferedImage buildShadow(boolean[][] mask) {
        int h = mask.length;
        int w = mask[0].length;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                if (mask[py][px]) img.setRGB(px, py, 0xff1a0e06);
            }
        }
        return img;
    }

    /**
     * Rotates a sprite into FRAME_COUNT frames (every 45 degrees) on a square canvas big enough
     * for any angle. Pixels are copied, not blended, so every frame stays crisp pixel art.
     */
    private static BufferedImage[] buildFrames(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        int d = (int) Math.ceil(Math.hypot(w, h));
        BufferedImage[] out = new BufferedImage[FRAME_COUNT];
        for (int k = 0; k < FRAME_COUNT; k++) {
            double a = k * 2 * Math.PI / FRAME_COUNT;
            double cs = Math.cos(a), sn = Math.sin(a);
            BufferedImage img = new BufferedImage(d, d, BufferedImage.TYPE_INT_ARGB);
            for (int dy = 0; dy < d; dy++) {
                for (int dx = 0; dx < d; dx++) {
                    double ux = dx + 0.5 - d / 2.0;
                    double uy = dy + 0.5 - d / 2.0;
                    int ix = (int) Math.floor(ux * cs + uy * sn + w / 2.0);
                    int iy = (int) Math.floor(-ux * sn + uy * cs + h / 2.0);
                    if (ix >= 0 && ix < w && iy >= 0 && iy < h) img.setRGB(dx, dy, src.getRGB(ix, iy));
                }
            }
            out[k] = img;
        }
        return out;
    }

    /** Which spin frame to show. The rock turns as it travels, so slow-motion slows the spin too. */
    private int frameIndex() {
        double radius = Math.max(width, height) / 2.0;
        double turns = (spinDir * y * 0.5 + x) / radius * FRAME_COUNT / (2 * Math.PI);
        return Math.floorMod((int) Math.floor(turns), FRAME_COUNT);
    }

    /** Draws a rotated frame centred on (cx, cy), snapped to the pixel grid. */
    private static void drawFrame(Graphics2D g2, BufferedImage img, double cx, double cy, int s) {
        int fw = img.getWidth() * s;
        int fh = img.getHeight() * s;
        g2.drawImage(img, MountainArt.snap((int) (cx - fw / 2.0)), MountainArt.snap((int) (cy - fh / 2.0)), fw, fh, null);
    }

    public void draw(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        int s = MountainArt.P;
        int sx = MountainArt.snap((int) x) - s; // compensate for the outline padding
        int sy = MountainArt.snap((int) y) - s;
        int dw = sprite.getWidth() * s;
        int dh = sprite.getHeight() * s;
        double cx = sx + dw / 2.0, cy = sy + dh / 2.0;
        int idx = frameIndex();

        Composite old = g2.getComposite();
        // Drop shadow cast onto the cliff.
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        drawFrame(g2, shadowFrames[idx], cx + 2 * s, cy + 3 * s, s);
        // Speed lines trailing behind the rock, opposite to the way it is moving.
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g2.setColor(Color.WHITE);
        drawTrail(g2, sx, sy, dw, dh, s);
        g2.setComposite(old);

        drawFrame(g2, frames[idx], cx, cy, s);
    }

    /**
     * Two streaks of pixels behind the rock. They point against its real movement
     * (down and sideways for a bouncing boulder), so a rock falling straight down
     * still gets a trail straight above it.
     */
    private void drawTrail(Graphics2D g2, int sx, int sy, int dw, int dh, int s) {
        double bx = -vx, by = -speed;           // direction pointing back along the path
        double len = Math.hypot(bx, by);
        if (len < 0.001) { bx = 0; by = -1; } else { bx /= len; by /= len; }
        double px = -by, py = bx;               // sideways offset between the two streaks
        double cx = sx + dw / 2.0, cy = sy + dh / 2.0;
        double reach = Math.abs(bx) * dw / 2.0 + Math.abs(by) * dh / 2.0 + s; // start past the rock's edge
        int[] counts = {3, 4};
        double[] offsets = {-dw / 6.0, dw / 6.0};
        for (int k = 0; k < counts.length; k++) {
            for (int i = 0; i < counts[k]; i++) {
                double d = reach + i * s;
                int tx = MountainArt.snap((int) (cx + bx * d + px * offsets[k]));
                int ty = MountainArt.snap((int) (cy + by * d + py * offsets[k]));
                g2.fillRect(tx, ty, s, s);
            }
        }
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x + width / 5, (int) y + height / 5, width * 3 / 5, height * 3 / 5);
    }
}