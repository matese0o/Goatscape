/**
 * Goat looks. Each skin has a coat palette, optional accessory pixels drawn
 * over the goat, and an {@link UnlockGoal} that the player has to meet.
 */
public enum Skin {
    CLASSIC("CLASSIC", new FreeGoal(), Palettes.CLASSIC, null),
    SCARF("RED SCARF", new AltitudeGoal(100), Palettes.CLASSIC, Accessories.SCARF),
    DRIP("DRIP", new RunsGoal(10), Palettes.CLASSIC, Accessories.DRIP),
    SHADOW("SHADOW", new AltitudeGoal(250), Palettes.SHADOW, null),
    COZY("COZY", new EdelweissGoal(25), Palettes.COZY, Accessories.BEANIE),
    FROGGY("FROGGY", new DashGoal(100), Palettes.FROGGY, Accessories.FROG_HAT),
    VAPORWAVE("VAPORWAVE", new RoarGoal(1), Palettes.VAPORWAVE, null),
    // Kept as GOLDEN so saved choices from older versions still load.
    GOLDEN("GOATED", new AltitudeGoal(500), Palettes.GOLDEN, Accessories.SPARKLE);

    public final String label;
    public final UnlockGoal goal;
    private final int[] palette;
    private final int[][] accessory;

    Skin(String label, UnlockGoal goal, int[] palette, int[][] accessory) {
        this.label = label;
        this.goal = goal;
        this.palette = palette;
        this.accessory = accessory == null ? new int[0][] : accessory;
    }

    public boolean unlocked() {
        return goal.isMet(Save.get());
    }

    public Skin next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public Skin previous() {
        return values()[(ordinal() + values().length - 1) % values().length];
    }

    /** The sprite codes, in palette order: fur light, coat, coat shade, leg shade, outline, horns, eye, nose, hooves. */
    private static final String CODES = "MWLGKHENB";

    /** ARGB colour for a goat sprite code, or 0 for transparent. */
    public int color(char code) {
        int i = CODES.indexOf(code);
        return i < 0 ? 0 : palette[i];
    }

    /** Pixels drawn over the goat facing right: {column, row, ARGB colour}. */
    public int[][] accessory() {
        return accessory;
    }

    /** Coat colours, in the order of {@link #CODES}. */
    private static final class Palettes {
        static final int[] CLASSIC = {
            0xffffffff, 0xfff4f3e8, 0xffd3d2c4, 0xffa8a99f, 0xff3a3d45, 0xff1e1b1a, 0xff0e0e12, 0xff26262b, 0xff141417};
        static final int[] SHADOW = {
            0xff6a7182, 0xff444a58, 0xff323743, 0xff272a33, 0xff0c0d11, 0xffe2dac2, 0xffffd23f, 0xff101014, 0xff08080a};
        static final int[] GOLDEN = {
            0xfffff6c2, 0xffffd65a, 0xffe5a836, 0xffbd8424, 0xff6b4210, 0xff8a5a12, 0xff2a1a06, 0xff4a2e0a, 0xff5a380c};
        static final int[] COZY = {
            0xfff6f0ff, 0xffe6dbfb, 0xffcbbcef, 0xffa99bd6, 0xff3d3450, 0xff6b4a3a, 0xff141018, 0xff3a2a3a, 0xff2a2030};
        static final int[] FROGGY = {
            0xfff2fff0, 0xffd9f5d0, 0xffb2e0a6, 0xff8cc47e, 0xff2c4a2a, 0xff2a3a22, 0xff0e140e, 0xff1f2a1c, 0xff15200f};
        static final int[] VAPORWAVE = {
            0xffffe6f6, 0xffffa6dc, 0xff7fd8ff, 0xff5ab0e8, 0xff3a1f5c, 0xffb05cff, 0xff1a0a2a, 0xff2a1440, 0xff2a1440};
    }

    /** Accessory pixels, placed on the goat sprite facing right. */
    private static final class Accessories {
        private static final int RED = 0xffe03a45, RED_DARK = 0xffa3202c;
        private static final int GOLD = 0xffffd23f, GOLD_DARK = 0xffc8962a;
        private static final int LENS = 0xff15151c, GLINT = 0xff7fd3ff;
        private static final int PINK = 0xffff8fb8, PINK_DARK = 0xffd9628f, WHITE = 0xffffffff;
        private static final int GREEN = 0xff6cc24a, GREEN_DARK = 0xff3f8a35, BLACK = 0xff101010;

        static final int[][] SCARF = {
            {18, 6, RED}, {19, 6, RED_DARK},
            {18, 7, RED}, {19, 7, RED_DARK}, {20, 7, RED_DARK},
            {18, 8, RED}, {19, 8, RED}, {20, 8, RED_DARK},
            {18, 9, RED}, {19, 9, RED}, {20, 9, RED_DARK},
            {18, 10, RED}, {19, 10, RED_DARK},
            {17, 10, RED}, {16, 11, RED}, {17, 11, RED_DARK}, {15, 12, RED}, {16, 12, RED_DARK}, {15, 13, RED_DARK},
        };

        /** Pixel shades over the eye and a gold chain across the chest. */
        static final int[][] DRIP = {
            {19, 4, LENS}, {20, 4, LENS}, {21, 4, LENS},
            {21, 5, LENS}, {22, 5, GLINT}, {23, 5, LENS}, {24, 5, LENS}, {25, 5, LENS},
            {21, 6, LENS}, {22, 6, LENS}, {23, 6, GLINT}, {24, 6, LENS}, {25, 6, LENS},
            {22, 7, LENS}, {23, 7, LENS}, {24, 7, LENS},
            {20, 8, GOLD}, {20, 9, GOLD_DARK}, {21, 10, GOLD}, {22, 11, GOLD_DARK},
            {23, 11, GOLD}, {23, 10, GOLD}, {22, 12, GOLD},
        };

        /** A pink knit beanie with a pompom; the horns tuck under it. */
        static final int[][] BEANIE = {
            {22, 0, WHITE}, {23, 0, WHITE}, {21, 0, 0}, {20, 0, 0},
            {21, 1, PINK}, {22, 1, PINK}, {23, 1, PINK}, {24, 1, PINK},
            {20, 2, PINK}, {21, 2, PINK_DARK}, {22, 2, PINK}, {23, 2, PINK_DARK}, {24, 2, PINK}, {25, 2, PINK},
            {19, 3, PINK}, {20, 3, PINK}, {21, 3, PINK_DARK}, {22, 3, PINK}, {23, 3, PINK_DARK}, {24, 3, PINK},
            {25, 3, PINK_DARK}, {26, 3, PINK},
            {19, 4, PINK_DARK}, {20, 4, WHITE}, {21, 4, PINK_DARK}, {22, 4, WHITE}, {23, 4, PINK_DARK},
            {24, 4, WHITE}, {25, 4, PINK_DARK}, {26, 4, PINK_DARK},
        };

        /** A green frog hat with two googly eyes on top. */
        static final int[][] FROG_HAT = {
            {20, 0, WHITE}, {21, 0, WHITE}, {20, 1, WHITE}, {21, 1, BLACK},
            {24, 0, WHITE}, {25, 0, WHITE}, {24, 1, WHITE}, {25, 1, BLACK},
            {20, 2, GREEN}, {21, 2, GREEN}, {22, 2, GREEN}, {23, 2, GREEN}, {24, 2, GREEN}, {25, 2, GREEN},
            {20, 3, GREEN}, {21, 3, GREEN}, {22, 3, GREEN}, {23, 3, GREEN}, {24, 3, GREEN}, {25, 3, GREEN},
            {21, 4, GREEN_DARK}, {22, 4, GREEN_DARK}, {23, 4, GREEN_DARK}, {24, 4, GREEN_DARK}, {25, 4, GREEN_DARK},
            {22, 1, 0}, {23, 1, 0},
        };

        /** Two four-point twinkles around the golden goat, and a crown-like shine on the horns. */
        static final int[][] SPARKLE = {
            {3, 2, GOLD}, {3, 3, GOLD}, {1, 4, GOLD}, {2, 4, GOLD}, {3, 4, WHITE}, {4, 4, GOLD}, {5, 4, GOLD},
            {3, 5, GOLD}, {3, 6, GOLD},
            {12, 1, GOLD}, {11, 2, GOLD}, {12, 2, WHITE}, {13, 2, GOLD}, {12, 3, GOLD},
            {21, 0, WHITE}, {22, 1, WHITE},
        };
    }
}
