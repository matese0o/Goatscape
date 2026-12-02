/** The possible results of opening a mystery crate. frames = 0 means the effect is instant. */
public enum CrateEffect {
    SPEED_BOOST("SPEED BOOST", true, 360, 0x6cc24a),
    DOUBLE_POINTS("DOUBLE POINTS", true, 480, 0xffd23f),
    EXTRA_HEART("EXTRA HEART", true, 0, 0xe8414f),
    FREE_HELMET("FREE HELMET", true, 0, 0xffc93c),
    REVERSED("REVERSED CONTROLS", false, 360, 0xc77dff),
    BIG_ROCKS("BIGGER ROCKS", false, 480, 0xff8a80),
    FAST_ROCKS("FASTER ROCKS", false, 420, 0xff8a80);

    public final String label;
    public final boolean good;
    public final int frames;
    public final int color;

    CrateEffect(String label, boolean good, int frames, int color) {
        this.label = label;
        this.good = good;
        this.frames = frames;
        this.color = color;
    }
}