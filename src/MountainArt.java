import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Pixel-art renderer. Everything is painted on a low-resolution canvas and
 * scaled up by {@link #P} with nearest-neighbour sampling, so the whole game
 * shares one chunky pixel grid.
 */
public final class MountainArt {
    /** Size of one art pixel on screen. */
    public static final int P = 4;

    /** Minimum columns (in art pixels) of open sky on each side of the cliff. */
    private static final int WALL_INSET = 28;
    private static final int WALL_WOBBLE = 12;

    private static final float[][] BAYER = {
        {0.03f, 0.53f, 0.15f, 0.65f},
        {0.78f, 0.28f, 0.90f, 0.40f},
        {0.21f, 0.71f, 0.09f, 0.59f},
        {0.96f, 0.46f, 0.84f, 0.34f},
    };

    // Cliff palette: three stone tones, each lit / base / shade.
    // All warm browns, so the cool slate falling rocks always contrast.
    private static final int[] ROCK_LIT = {0xd39f6c, 0xc28d5c, 0xc78a62};
    private static final int[] ROCK_BASE = {0xa8744a, 0x95653f, 0x9a5f3f};
    private static final int[] ROCK_SHADE = {0x7a5234, 0x6c4a2f, 0x6e412b};
    private static final int CRACK = 0x4a2f1f;
    private static final int CLIFF_OUTLINE = 0x3a261a;
    private static final int RIM_LIT = 0xe0b07a;
    private static final int RIM_SHADE = 0x5a3a25;

    /** Altitude zone: 0 pine forest, 1 red cliffs, 2 snowfields, 3 starry summit. */
    private static int biome = 0;

    private static final int[][] SKIES = {
        {0x3b7bc4, 0x4889cf, 0x5898d8, 0x6aa7df, 0x80b6e6, 0x99c6ec},
        {0x3a3f8f, 0x5d4a9c, 0x8f4f95, 0xc95f80, 0xee8a6c, 0xf7b977},
        {0x6f9fcf, 0x82afd8, 0x97bee0, 0xabcce6, 0xc2dbec, 0xd8e8f2},
        {0x060a1c, 0x0a1029, 0x0f1836, 0x152045, 0x1c2a55, 0x253666},
    };
    private static final int[][] CLOUDS = {
        {0xffffff, 0xd6e4f1}, {0xffe2cc, 0xf0a98f}, {0xffffff, 0xe3ecf4}, {0x4a5480, 0x353e66},
    };

    private static BufferedImage canvas;
    private static int[] pixels;
    // The distant scenery of every zone at the current size. The zone in play is
    // built at once; the others are built in the background so that reaching a
    // new zone just swaps the picture (building one takes a moment in the browser).
    private static final int[][] backdrops = new int[SKIES.length][];
    private static java.util.concurrent.Future<?>[] backdropJobs = new java.util.concurrent.Future<?>[SKIES.length];
    private static final java.util.concurrent.ExecutorService BUILDER =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "scenery");
                t.setDaemon(true);
                return t;
            });
    private static int canvasW;
    private static int canvasH;

    // Cliff rows already drawn, by height on the mountain (wy), one store per zone.
    // A row depends only on wy, the width and the zone, so each is drawn once and
    // then copied. The next zone's rows for the cliff on screen are drawn a few
    // at a time in advance, so reaching that zone doesn't redraw the whole cliff
    // in one frame.
    private static final int[][] cliffRows = new int[SKIES.length][];
    private static final int[][] cliffRowWy = new int[SKIES.length][];
    private static int cliffRowsW = -1, cliffSlots = -1;
    private static final int ROWS_AHEAD_PER_FRAME = 8;

    private MountainArt() {}

    // ------------------------------------------------------------------ layout

    private static int lowW(int width) {
        return (width + P - 1) / P;
    }

    /** Left edge of the cliff in art pixels: the cliff spans the window, like the old road. */
    private static int cliffLeft(int w) {
        return WALL_INSET;
    }

    private static int cliffRight(int w) {
        return w - cliffLeft(w);
    }

    /** Left edge (screen px) of the always-climbable part of the cliff. */
    public static int playLeft(int width) {
        return cliffLeft(lowW(width)) * P;
    }

    /** Right edge (screen px) of the always-climbable part of the cliff. */
    public static int playRight(int width) {
        return cliffRight(lowW(width)) * P;
    }

    /** Rounds a screen coordinate down onto the art-pixel grid. */
    public static int snap(int v) {
        return v - Math.floorMod(v, P);
    }

    // -------------------------------------------------------------- background

    /** Switches the scenery palette for an altitude zone. */
    public static void setBiome(int b) {
        biome = b;
    }

    /** Recolours a scenery pixel for the current altitude zone. */
    private static int tint(int c, int zone) {
        int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
        switch (zone) {
            case 1 -> { // warm sunset light on red sandstone
                r = Math.min(255, r * 112 / 100 + 10);
                g = g * 90 / 100;
                b = b * 80 / 100;
            }
            case 2 -> { // frosty: desaturate and lighten
                int grey = (r * 3 + g * 6 + b) / 10;
                r = (r * 5 + grey * 3 + 0xe4 * 2) / 10;
                g = (g * 5 + grey * 3 + 0xec * 2) / 10;
                b = (b * 5 + grey * 3 + 0xf4 * 2) / 10;
            }
            case 3 -> { // moonlit night
                r = r * 36 / 100;
                g = g * 42 / 100 + 4;
                b = b * 60 / 100 + 14;
            }
            default -> { }
        }
        return (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    public static void drawBackground(Graphics2D g, int width, int height, int scrollOffset) {
        drawBackground(g, width, height, scrollOffset, new int[0]);
    }

    /**
     * Draws the background with colour washes (ARGB) blended in. The browser
     * version uses this instead of see-through layers over the whole screen.
     */
    public static void drawBackground(Graphics2D g, int width, int height, int scrollOffset, int[] tints) {
        int w = lowW(width);
        int h = (height + P - 1) / P;
        if (w <= 0 || h <= 0) return;

        if (canvas == null || canvasW != w || canvasH != h) {
            canvasW = w;
            canvasH = h;
            canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            pixels = ((DataBufferInt) canvas.getRaster().getDataBuffer()).getData();
            prepareBackdrops(w, h);
        }

        System.arraycopy(backdropFor(biome), 0, pixels, 0, pixels.length);
        drawClouds(w, h, scrollOffset);
        drawCliffFace(w, h, scrollOffset / P);
        for (int tint : tints) blend(pixels, tint);

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(canvas, 0, 0, w * P, h * P, null);
    }

    /** Starts building every zone's scenery for a new size (the old size's are dropped). */
    private static void prepareBackdrops(int w, int h) {
        for (int z = 0; z < SKIES.length; z++) {
            if (backdropJobs[z] != null) backdropJobs[z].cancel(false);
            backdrops[z] = null;
        }
        java.util.concurrent.Future<?>[] jobs = new java.util.concurrent.Future<?>[SKIES.length];
        for (int z = 0; z < SKIES.length; z++) {
            final int zone = z;
            final int[][] into = backdrops;
            jobs[z] = BUILDER.submit(() -> {
                int[] built = buildBackdrop(w, h, zone);
                synchronized (into) {
                    if (canvasW == w && canvasH == h && into[zone] == null) into[zone] = built;
                }
            });
        }
        backdropJobs = jobs;
    }

    /** The scenery of a zone at the current size, built now if it isn't ready yet. */
    private static int[] backdropFor(int zone) {
        synchronized (backdrops) {
            if (backdrops[zone] == null) backdrops[zone] = buildBackdrop(canvasW, canvasH, zone);
            return backdrops[zone];
        }
    }

    /** Lays a see-through colour (ARGB) over every pixel, like a translucent fillRect. */
    private static void blend(int[] px, int argb) {
        int a = argb >>> 24;
        if (a == 0) return;
        int na = 255 - a;
        int r = ((argb >> 16) & 0xff) * a, gr = ((argb >> 8) & 0xff) * a, b = (argb & 0xff) * a;
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            px[i] = (((((p >> 16) & 0xff) * na + r) / 255) << 16)
                    | (((((p >> 8) & 0xff) * na + gr) / 255) << 8)
                    | (((p & 0xff) * na + b) / 255);
        }
    }

    /** Static distant scenery: sky, two snowy ranges, valley haze and pines. */
    private static int[] buildBackdrop(int w, int h, int zone) {
        int[] out = new int[w * h];
        java.util.Arrays.fill(out, -1); // -1 = sky, filled in at the end

        drawRange(out, w, h, new float[][]{
            {-0.05f, 0.36f}, {0.12f, 0.24f}, {0.33f, 0.33f}, {0.55f, 0.16f},
            {0.80f, 0.26f}, {1.02f, 0.30f}},
            1.25f, 0x8aa0bb, 0x6c83a1, 0xf5f8fb, 0xc3d3e4, 1);
        drawRange(out, w, h, new float[][]{
            {-0.02f, 0.47f}, {0.20f, 0.39f}, {0.44f, 0.50f}, {0.72f, 0.37f},
            {0.96f, 0.45f}},
            1.0f, 0x627891, 0x4b5f78, 0xe9f0f6, 0xaebfd2, 2);

        // Valley haze fading into a dark forest floor.
        int valley = h * 70 / 100;
        int forest = h * 80 / 100;
        for (int y = valley; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c;
                if (y < forest) {
                    float t = (y - valley) / (float) (forest - valley);
                    c = t > BAYER[y & 3][x & 3] ? 0x5b7f74 : 0x7896a4;
                } else {
                    c = 0x2a4f39;
                }
                out[y * w + x] = c;
            }
        }

        // Two rows of pines: a dim back row and a brighter front row.
        drawPines(out, w, h, valley + 6, 0x2d5f48, 0x21483a, 11);
        drawPines(out, w, h, forest + 2, 0x2f7048, 0x1d4c33, 23);

        int[] sky = SKIES[zone];
        int horizon = h * 62 / 100;
        boolean[] isSky = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (out[i] != -1) {
                    out[i] = tint(out[i], zone);
                    continue;
                }
                isSky[i] = true;
                float t = Math.min(1f, y / (float) horizon) * (sky.length - 1);
                int band = (int) t;
                if (band < sky.length - 1 && t - band > BAYER[y & 3][x & 3]) band++;
                int c = sky[band];
                if (zone == 3) { // stars
                    int k = hash(x, y * 3 + 7) % 150;
                    if (k == 0) c = 0xffffff;
                    else if (k == 1) c = 0x9fb4ff;
                }
                out[i] = c;
            }
        }
        if (zone == 3) drawDisc(out, isSky, w, h, w * 78 / 100, h * 13 / 100, Math.max(4, w / 40), 0xf4f1dc, 0xd8d4bc);
        if (zone == 1) drawDisc(out, isSky, w, h, w * 22 / 100, h * 40 / 100, Math.max(5, w / 22), 0xffe0a0, 0xffc77a);
        return out;
    }

    /** Sun or moon, painted only over sky pixels so it sits behind the ranges. */
    private static void drawDisc(int[] out, boolean[] isSky, int w, int h, int cx, int cy, int r,
            int lit, int shade) {
        for (int y = cy - r; y <= cy + r; y++) {
            for (int x = cx - r; x <= cx + r; x++) {
                if (x < 0 || y < 0 || x >= w || y >= h || !isSky[y * w + x]) continue;
                int dx = x - cx, dy = y - cy;
                if (dx * dx + dy * dy > r * r) continue;
                out[y * w + x] = (dx + dy > r / 2) ? shade : lit;
            }
        }
    }

    private static void drawRange(int[] out, int w, int h, float[][] peaks, float slope,
            int rockLit, int rockShade, int snowLit, int snowShade, int seed) {
        int snowDepth = Math.max(4, h * 9 / 100);
        for (int x = 0; x < w; x++) {
            int ridge = Integer.MAX_VALUE;
            int peakX = 0;
            int peakY = 0;
            for (float[] p : peaks) {
                int px = Math.round(p[0] * w);
                int py = Math.round(p[1] * h);
                int r = py + Math.round(Math.abs(x - px) * slope);
                if (r < ridge) {
                    ridge = r;
                    peakX = px;
                    peakY = py;
                }
            }
            ridge += hash(x, seed) % 2;
            boolean lit = x < peakX;
            int snowLine = peakY + snowDepth + hash(x / 2, seed + 7) % 5;
            if (x % 3 == 0) snowLine += hash(x, seed + 3) % 7; // streaks
            for (int y = Math.max(0, ridge); y < h; y++) {
                boolean snow = y < snowLine;
                int c = snow ? (lit ? snowLit : snowShade) : (lit ? rockLit : rockShade);
                out[y * w + x] = c;
            }
        }
    }

    private static void drawPines(int[] out, int w, int h, int baseY, int lit, int shade, int seed) {
        int x = -2 + hash(seed, 1) % 4;
        int i = 0;
        while (x < w + 4) {
            int hh = hash(i, seed);
            int treeH = 9 + hh % 8;
            int bottom = baseY + (hh >>> 8) % 4;
            for (int k = 0; k < treeH; k++) {
                int y = bottom - treeH + k;
                int half = (k % 4) / 2 + k / 3; // tiered branches
                for (int dx = -half; dx <= half; dx++) {
                    put(out, w, h, x + dx, y, dx <= 0 ? lit : shade);
                }
            }
            put(out, w, h, x, bottom, 0x4a3324);
            put(out, w, h, x, bottom + 1, 0x4a3324);
            x += 5 + (hh >>> 4) % 4;
            i++;
        }
    }

    private static void put(int[] out, int w, int h, int x, int y, int c) {
        if (x >= 0 && x < w && y >= 0 && y < h) out[y * w + x] = c;
    }

    private static void drawClouds(int w, int h, int scrollOffset) {
        float[][] clouds = {{0.10f, 0.10f, 1.0f}, {0.62f, 0.07f, 1.2f},
            {0.36f, 0.22f, 0.8f}, {0.86f, 0.19f, 0.9f}};
        int drift = scrollOffset / 24;
        int[] cloud = CLOUDS[biome];
        for (float[] c : clouds) {
            float s = c[2];
            int cx = Math.floorMod(Math.round(c[0] * w) + drift, w + 40) - 30;
            int cy = Math.round(c[1] * h);
            float[][] puffs = {{6 * s, -3 * s, 4 * s}, {13 * s, -6 * s, 6.5f * s},
                {21 * s, -4 * s, 4.5f * s}, {26 * s, -2 * s, 3 * s}};
            int cw = Math.round(30 * s);
            int ch = Math.round(13 * s);
            for (int ly = -ch; ly <= 0; ly++) {
                for (int lx = 0; lx <= cw; lx++) {
                    boolean inside = false;
                    for (float[] p : puffs) {
                        float dx = lx - p[0];
                        float dy = ly - p[1];
                        if (dx * dx + dy * dy <= p[2] * p[2]) {
                            inside = true;
                            break;
                        }
                    }
                    if (!inside) continue;
                    put(pixels, w, h, cx + lx, cy + ly, ly > -2 ? cloud[1] : cloud[0]);
                }
            }
        }
    }

    /** The scrolling boulder cliff the goat climbs. */
    private static void drawCliffFace(int w, int h, int scroll) {
        int slots = h + 16;
        if (cliffRowsW != w || cliffSlots < slots) {
            for (int z = 0; z < SKIES.length; z++) {
                cliffRows[z] = null;
                cliffRowWy[z] = null;
            }
            cliffRowsW = w;
            cliffSlots = slots;
        }
        int[] rowsOf = zoneRows(biome);
        for (int y = 0; y < h; y++) {
            int wy = y - scroll;
            int slot = cliffRow(biome, wy, w);
            if (slot < 0) continue;
            int from = Math.max(0, cliffLeft(w) - wobble(wy, 11));
            int to = Math.min(w, cliffRight(w) + wobble(wy, 23));
            System.arraycopy(rowsOf, slot * w + from, pixels, y * w + from, to - from);
        }

        int next = biome + 1;
        if (next < SKIES.length) {
            int budget = ROWS_AHEAD_PER_FRAME;
            for (int y = 0; y < h && budget > 0; y++) {
                int wy = y - scroll;
                int slot = Math.floorMod(wy, cliffSlots);
                if (zoneRows(next) != null && cliffRowWy[next][slot] != wy) {
                    cliffRow(next, wy, w);
                    budget--;
                }
            }
        }
    }

    private static int[] zoneRows(int zone) {
        if (cliffRows[zone] == null) {
            cliffRows[zone] = new int[cliffSlots * cliffRowsW];
            cliffRowWy[zone] = new int[cliffSlots];
            java.util.Arrays.fill(cliffRowWy[zone], Integer.MIN_VALUE);
        }
        return cliffRows[zone];
    }

    /** Draws cliff row wy of a zone into its store if it isn't there yet; returns its slot, or -1 if the row is empty. */
    private static int cliffRow(int zone, int wy, int w) {
        int left = cliffLeft(w) - wobble(wy, 11);
        int right = cliffRight(w) + wobble(wy, 23);
        int from = Math.max(0, left);
        int to = Math.min(w, right);
        if (from >= to) return -1;
        int[] rows = zoneRows(zone);
        int[] rowWy = cliffRowWy[zone];
        int slot = Math.floorMod(wy, rowWy.length);
        if (rowWy[slot] != wy) {
            int base = slot * w;
            for (int x = from; x < to; x++) {
                int c;
                if (x == left || x == right - 1) c = CLIFF_OUTLINE;
                else if (x < left + 3) c = RIM_LIT;
                else if (x >= right - 3) c = RIM_SHADE;
                else c = rockTexture(x, wy, zone);
                rows[base + x] = tint(c, zone);
            }
            rowWy[slot] = wy;
        }
        return slot;
    }

    private static int wobble(int wy, int seed) {
        int cell = 9;
        int i = Math.floorDiv(wy, cell);
        float f = Math.floorMod(wy, cell) / (float) cell;
        int a = hash(i, seed) % (WALL_WOBBLE + 1);
        int b = hash(i + 1, seed) % (WALL_WOBBLE + 1);
        return Math.round(a + (b - a) * f);
    }

    /**
     * Voronoi boulders lit from the top-left. The wall is kept calm so the falling
     * rocks stand out: fewer cracks, snow only in the snowfields and at night, no
     * random speckles, and soft dithered lighting on every stone.
     */
    private static int rockTexture(int x, int wy, int zone) {
        final int grid = 20;
        int gx = Math.floorDiv(x, grid);
        int gy = Math.floorDiv(wy, grid);
        float d1 = Float.MAX_VALUE;
        float d2 = Float.MAX_VALUE;
        int bestId = 0;
        int secondId = 0;
        int bestFx = 0;
        int bestFy = 0;
        for (int oy = -1; oy <= 1; oy++) {
            for (int ox = -1; ox <= 1; ox++) {
                int cx = gx + ox;
                int cy = gy + oy;
                int id = hash(cx, cy * 7 + 3);
                int fx = cx * grid + 2 + id % (grid - 4);
                int fy = cy * grid + 2 + (id >>> 8) % (grid - 4);
                float dx = x - fx;
                float dy = wy - fy;
                float d = dx * dx + dy * dy;
                if (d < d1) {
                    d2 = d1;
                    secondId = bestId;
                    d1 = d;
                    bestId = id;
                    bestFx = fx;
                    bestFy = fy;
                } else if (d < d2) {
                    d2 = d;
                    secondId = id;
                }
            }
        }

        float edge = (float) (Math.sqrt(d2) - Math.sqrt(d1));
        int dx = x - bestFx;
        int dy = wy - bestFy;
        // About half of the neighbouring stones fuse into bigger slabs with no crack
        // between them, so the wall is calmer instead of covered in lines.
        boolean fused = hash(Math.min(bestId, secondId), Math.max(bestId, secondId)) % 2 == 0;
        if (edge < 1.1f && !fused) return dy > 0 ? CRACK : ROCK_SHADE[(bestId >>> 4) % 3];

        // Lit from above: top rims catch light, bottom rims fall into shadow.
        int slant = dy * 2 + dx;
        boolean rim = edge < 1.6f && !fused;

        // Snow only where it belongs: plenty in the snowfields, a little at night, none elsewhere.
        int snowEvery = zone == 2 ? 3 : zone == 3 ? 12 : 0;
        if (snowEvery > 0 && bestId % snowEvery == 0 && dy < -1) {
            return rim && slant < 0 ? 0xffffff : 0xe1e9f0; // snow cap
        }
        if (bestId % 30 == 1 && dy < -2) {
            return (x + wy) % 3 == 0 ? 0x56702c : 0x6f8f3a; // moss / alpine grass
        }

        int tone = (bestId >>> 4) % 3;
        if (rim) return slant < 0 ? ROCK_LIT[tone] : ROCK_SHADE[tone];

        // Soft top-left lighting on every stone: dithered bands from lit to shade.
        float light = (dx * 0.6f + dy * 0.8f) / (grid * 0.5f);
        float v = light + (BAYER[wy & 3][x & 3] - 0.5f) * 0.5f;
        if (v < -0.4f) return ROCK_LIT[tone];
        if (v > 0.5f) return ROCK_SHADE[tone];
        return ROCK_BASE[tone];
    }

    // ------------------------------------------------------------------- goat

    // Mountain goat, facing right: curved black horns, long face and beard,
    // shoulder hump, shaggy "pantaloons" on the legs. Two leg frames for walking.
    private static final String[] GOAT_BODY = {
        "....................HH......",
        ".....................HH.....",
        "......................HH....",
        "......................HHKK..",
        "..............KKKKKKKLKWWK..",
        "......KKKKKKKKMMMMMMWWWEWK..",
        "..KKKKWWWWWWWWWWWWWWKWWWWK..",
        ".KWWWWWWWWWWWWWWWWWWLKWWWWK.",
        ".KWWWWWWWWWWWWWWWWWWLWKWWWNN",
        ".KWWWWWWWWWWWWWWWWWWLWWKWWK.",
        ".KWWWWWWWWWWWWWWWWWWLWWWKWK.",
        ".KLWWWWWWWWWWWWWWWWWLWWWKWK.",
        "..KLWWWWWWWWWWWWWWWWLWWK.K..",
        "..KGLLLLLLLLLLLLLLLLLLLK....",
        "..KWWLWWK.....KWWWLWWK......",
        "...KWKKWK......KWWKWWK......",
    };

    private static final String[][] GOAT_LEGS = {
        {
            "...KGKKGK......KGK.KGK......",
            "...KGKKGK......KGK.KGK......",
            "...BBBBBB......BBB.BBB......",
        },
        {
            "..KGK..KGK....KGK...KGK.....",
            "..KGK..KGK....KGK...KGK.....",
            "..BBB..BBB....BBB...BBB.....",
        },
    };

    /** [skin] -> [frame][0 = facing right, 1 = facing left] */
    private static final java.util.EnumMap<Skin, BufferedImage[][]> GOATS = new java.util.EnumMap<>(Skin.class);

    private static BufferedImage goat(Skin skin, int frame, boolean faceLeft) {
        BufferedImage[][] set = GOATS.computeIfAbsent(skin, k -> new BufferedImage[][]{
            {buildGoat(k, 0, false), buildGoat(k, 0, true)},
            {buildGoat(k, 1, false), buildGoat(k, 1, true)},
        });
        return set[frame & 1][faceLeft ? 1 : 0];
    }

    private static BufferedImage buildGoat(Skin skin, int frame, boolean faceLeft) {
        String[] rows = new String[GOAT_BODY.length + GOAT_LEGS[frame].length];
        System.arraycopy(GOAT_BODY, 0, rows, 0, GOAT_BODY.length);
        System.arraycopy(GOAT_LEGS[frame], 0, rows, GOAT_BODY.length, GOAT_LEGS[frame].length);
        int w = rows[0].length();
        int h = rows.length;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(faceLeft ? w - 1 - x : x, y, skin.color(rows[y].charAt(x)));
            }
        }
        // The skin's accessory (scarf, shades, hat...) goes on top; colour 0 erases a pixel.
        for (int[] p : skin.accessory()) {
            int x = faceLeft ? w - 1 - p[0] : p[0];
            img.setRGB(x, p[1], p[2]);
        }
        return img;
    }

    public static int goatWidth(int scale) {
        return goat(Skin.CLASSIC, 0, false).getWidth() * scale;
    }

    public static int goatHeight(int scale) {
        return goat(Skin.CLASSIC, 0, false).getHeight() * scale;
    }

    public static void drawGoat(Graphics2D g, int x, int y, boolean faceLeft, int scale) {
        drawGoat(g, x, y, faceLeft, scale, 0);
    }

    public static void drawGoat(Graphics2D g, int x, int y, boolean faceLeft, int scale, int frame) {
        drawGoat(g, x, y, faceLeft, scale, frame, Skin.CLASSIC);
    }

    /** Draws walking frame 0 or 1 in the given skin. */
    public static void drawGoat(Graphics2D g, int x, int y, boolean faceLeft, int scale, int frame, Skin skin) {
        BufferedImage img = goat(skin, frame, faceLeft);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // Soft pixel shadow under the hooves.
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        g.setColor(Color.BLACK);
        g.fillRect(x + 2 * scale, y + img.getHeight() * scale, (img.getWidth() - 4) * scale, scale);
        g.setComposite(old);
        g.drawImage(img, x, y, img.getWidth() * scale, img.getHeight() * scale, null);
    }

    // ---------------------------------------------------------------- sprites

    /** Builds a sprite from rows of codes; each code maps to the colour at the same index. */
    public static BufferedImage sprite(String[] rows, String codes, int... colors) {
        int h = rows.length;
        int w = rows[0].length();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = codes.indexOf(rows[y].charAt(x));
                if (i >= 0) img.setRGB(x, y, 0xff000000 | colors[i]);
            }
        }
        return img;
    }

    public static void drawSprite(Graphics2D g, BufferedImage img, int x, int y, int scale) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, x, y, img.getWidth() * scale, img.getHeight() * scale, null);
    }

    // --------------------------------------------------------------------- UI

    /** Dark translucent panel with notched pixel corners, like the buttons. */
    public static void drawPanel(Graphics2D g, int x, int y, int w, int h) {
        int s = P;
        g.setColor(new Color(16, 32, 52, 190));
        g.fillRect(x + s, y, w - 2 * s, h);
        g.fillRect(x, y + s, w, h - 2 * s);
        g.setColor(new Color(239, 240, 220));
        g.fillRect(x + s, y, w - 2 * s, s / 2);
        g.fillRect(x + s, y + h - s / 2, w - 2 * s, s / 2);
        g.fillRect(x, y + s, s / 2, h - 2 * s);
        g.fillRect(x + w - s / 2, y + s, s / 2, h - 2 * s);
    }

    /** Text with a hard one-pixel drop shadow. */
    public static void drawShadowText(Graphics2D g, String text, int x, int y, Color color) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(new Color(18, 30, 44));
        g.drawString(text, x + 3, y + 3);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    static int hash(int a, int b) {
        int h = a * 0x27d4eb2d ^ b * 0x165667b1;
        h ^= h >>> 15;
        h *= 0x2c1b3c6d;
        h ^= h >>> 12;
        h *= 0x297a2d39;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }
}