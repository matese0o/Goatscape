import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * One run of the game: the model in Model-View-Controller. It holds the goat,
 * every object on the cliff, the score and the current {@link GameState}, and
 * advances them one frame at a time with {@link #update()}.
 *
 * It has no Swing code, so the rules can be tested without a window:
 * {@link GamePanel} feeds it input and draws it, and sounds go through a
 * {@link SoundPlayer}.
 */
public class GameSession {
    public static final int COUNTDOWN_STEP = 50;  // frames per countdown number
    public static final int SLOWMO_FRAMES = 300;

    // Mountain Rage: the meter fills while you climb, then the mountain roars.
    public static final int RAGE_MAX = 2100;      // frames to fill (about 35 s)
    public static final int ROAR_FRAMES = 180;    // length of the roar
    static final int ROAR_GRACE = 60;             // shake and banner only, before rocks start
    public static final int CALM_FRAMES = 420;    // calm moment after the roar
    static final int CALM_EDELWEISS_EVERY = 45;

    /** Frames without a hit between "NO HIT" streak banners (30 s). */
    public static final int STREAK_FRAMES = 1800;
    public static final int CLUTCH_POINTS = 50;
    static final int SCREAM_COOLDOWN = 40;

    private static final String[] STREAK_LINES = {"ON A ROLL", "UNTOUCHABLE", "LITERALLY GOATED", "OK THIS IS INSANE"};
    private static final String[] GAME_OVER_QUIPS = {
        "SKILL ISSUE", "THE MOUNTAIN SAID NO", "TOUCH GRASS (LITERALLY)", "IT'S GIVING GRAVITY",
        "BRO GOT BOULDERED", "NOT THE ROCKS AGAIN", "THAT WAS LOWKEY ROUGH", "GG. RUN IT BACK?",
    };
    private static final String[] NEW_BEST_QUIPS = {
        "YOU ATE. NO CRUMBS.", "GOATED RUN FR", "MAIN CHARACTER ENERGY", "NEW PB, NO CAP", "SHEESH!",
    };

    /** Altitude (m) where each zone starts, and its name. */
    public static final int[] BIOME_START = {0, 150, 350, 600};
    public static final String[] BIOME_NAME = {"PINE FOREST", "RED CLIFFS", "SNOWFIELDS", "STARRY SUMMIT"};

    private final SoundPlayer sound;
    private final Random rand;
    private final HazardSpawner spawner;
    private final CollisionManager collisions = new CollisionManager();
    private final Save save;

    private int width, height;
    private boolean placed;
    private final Player player;
    private final List<Hazard> hazards = new ArrayList<>();
    private final List<Warning> warnings = new ArrayList<>();
    private final List<IcePatch> icePatches = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private GameState state;
    private GameState stateBeforePause;
    private int countdown = 3 * COUNTDOWN_STEP;
    private int goTime;
    private int inputX, inputY;
    private boolean dashUsed;

    private double climbed;      // frames climbed (slower in slow-mo); altitude = climbed / 10
    private double climbBonus;   // extra climb points from DOUBLE POINTS
    private int bonus;           // points from edelweiss
    private int slowmo;
    private CrateEffect crateEffect;
    private int crateTime;

    private double rage;
    private int roarTime, calmTime, roarCount;
    private boolean rumbled;     // played the warning rumble for this build-up

    private int biome;
    private String bannerTitle = "", bannerSub = "";
    private int bannerTime;
    private int shake;
    private double scroll;
    private int tick, lastRumble = -999;

    // Counts for this run, added to the lifetime totals at the end.
    private int edelweissCount, dashCount, roarsSurvived, clutchCount;
    private int noHitFrames;
    private int screamCooldown;

    private boolean newBest;
    private final List<Skin> newSkins = new ArrayList<>();
    private String quip = "";

    /**
     * @param showBriefing start on the how-to-play card instead of the countdown
     * @param rand         source of randomness; pass a seeded one for repeatable tests
     */
    public GameSession(Skin skin, SoundPlayer sound, Random rand, Save save, boolean showBriefing) {
        this.sound = sound;
        this.rand = rand;
        this.save = save;
        this.spawner = new HazardSpawner(rand);
        this.player = new Player(0, 0, skin);
        this.state = showBriefing ? GameState.BRIEFING : GameState.COUNTDOWN;
        if (!showBriefing) sound.playSFX("beep");
    }

    /** Sets the size of the play area. The first call places the goat near the bottom. */
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        if (!placed) {
            player.setPosition((width - Player.WIDTH) / 2, height - Player.HEIGHT - 60);
            placed = true;
        } else {
            player.clampTo(left(), right(), height);
        }
    }

    // ------------------------------------------------------------------ state

    public GameState getState() {
        return state;
    }

    private void setState(GameState next) {
        if (!state.canMoveTo(next)) {
            throw new IllegalStateException("Can't go from " + state + " to " + next);
        }
        state = next;
    }

    /** Leaves the briefing card and starts the 3-2-1 countdown. */
    public void startCountdown() {
        if (state != GameState.BRIEFING) return;
        setState(GameState.COUNTDOWN);
        countdown = 3 * COUNTDOWN_STEP;
        sound.playSFX("beep");
    }

    /** Pauses, or resumes to whatever was happening before. Ignored on the briefing and game-over screens. */
    public void togglePause() {
        if (state == GameState.PAUSED) {
            setState(stateBeforePause);
        } else if (state == GameState.COUNTDOWN || state == GameState.PLAYING) {
            stateBeforePause = state;
            setState(GameState.PAUSED);
        }
    }

    // ------------------------------------------------------------------ input

    /** The direction keys held: each is -1, 0 or 1. */
    public void setInput(int dx, int dy) {
        inputX = Integer.signum(dx);
        inputY = Integer.signum(dy);
    }

    public int inputX() {
        return inputX;
    }

    public int inputY() {
        return inputY;
    }

    /** Dashes in the held direction, if playing and the dash is ready. */
    public void tryDash() {
        if (state != GameState.PLAYING) return;
        int dx = inputX, dy = inputY;
        if (hasEffect(CrateEffect.REVERSED)) { dx = -dx; dy = -dy; }
        if (!player.startDash(dx, dy)) return;
        sound.playSFX("dash");
        dashUsed = true;
        dashCount++;
        floatText(player.centerX(), player.getY() - 10, "DASH!", 0x7fd3ff);
    }

    // ------------------------------------------------------------------- loop

    /** The goat screams. Purely for fun, with a short cooldown so it can't be spammed. */
    public void scream() {
        if (screamCooldown > 0 || player == null) return;
        if (state != GameState.PLAYING && state != GameState.COUNTDOWN) return;
        screamCooldown = SCREAM_COOLDOWN;
        sound.playSFX("bleat");
        floatText(player.centerX(), player.getY() - 10, "AAAAAAH!", 0xffffff);
    }

    /** Advances the run by one frame (called 60 times a second). */
    public void update() {
        tick++;
        if (state != GameState.PAUSED && screamCooldown > 0) screamCooldown--;
        switch (state) {
            case COUNTDOWN -> updateCountdown();
            case PLAYING -> updateGame();
            default -> { }
        }
        if (state != GameState.PAUSED) updateEffects();
    }

    private void updateCountdown() {
        countdown--;
        if (countdown > 0 && countdown % COUNTDOWN_STEP == 0) sound.playSFX("beep");
        if (countdown == 0) {
            sound.playSFX("go");
            goTime = 45;
            setState(GameState.PLAYING);
        }
    }

    private void updateEffects() {
        for (Particle p : particles) p.update(this, 1);
        particles.removeIf(GameObject::isRemoved);
        if (shake > 0) shake--;
        if (goTime > 0) goTime--;
        if (bannerTime > 0) bannerTime--;
    }

    private void updateGame() {
        double ws = slowmo > 0 ? 0.5 : 1.0; // world speed
        climbed += ws;
        if (hasEffect(CrateEffect.DOUBLE_POINTS)) climbBonus += ws;
        scroll += GameObject.SCROLL_SPEED * ws;
        int alt = altitude();
        updateBiome(alt);
        updateStreak();
        player.update(this, ws);

        if (roarTime == 0 && calmTime == 0) spawner.spawn(this, alt, ws);
        updateRage(ws, alt);

        for (Warning w : new ArrayList<>(warnings)) {
            w.tick(ws);
            if (w.isReady()) {
                warnings.remove(w);
                hazards.add(w.getHazard());
                w.getHazard().onLaunch(this);
            }
        }

        // Polymorphism: each object moves in its own way.
        for (GameObject o : movingObjects()) o.update(this, ws);

        collisions.check(this);
        if (state == GameState.GAME_OVER) return;

        player.tickTimers();
        if (slowmo > 0) slowmo--;
        if (crateTime > 0 && --crateTime == 0) crateEffect = null;

        int bottom = height + 150;
        hazards.removeIf(o -> o.isRemoved() || o.getY() > bottom);
        icePatches.removeIf(o -> o.isRemoved() || o.getY() > bottom);
        pickups.removeIf(o -> o.isRemoved() || o.getY() > bottom);
    }

    private List<GameObject> movingObjects() {
        List<GameObject> all = new ArrayList<>(hazards);
        all.addAll(icePatches);
        all.addAll(pickups);
        return all;
    }

    /** A banner for every 30 seconds without a hit. */
    private void updateStreak() {
        noHitFrames++;
        if (noHitFrames % STREAK_FRAMES != 0 || bannerTime > 0) return;
        int n = noHitFrames / STREAK_FRAMES;
        banner("NO HIT " + (n * STREAK_FRAMES / 60) + "s", STREAK_LINES[Math.min(n, STREAK_LINES.length) - 1], 110);
        sound.playSFX("unlock");
    }

    private void updateBiome(int alt) {
        int b = 0;
        for (int i = 0; i < BIOME_START.length; i++) if (alt >= BIOME_START[i]) b = i;
        if (b != biome) {
            biome = b;
            banner(BIOME_NAME[b], BIOME_START[b] + " m", 160);
            sound.playSFX("unlock");
        }
    }

    // ------------------------------------------------------------ mountain rage

    private void updateRage(double ws, int alt) {
        if (roarTime > 0) {
            roarTime--;
            shake = Math.max(shake, 10);
            int since = ROAR_FRAMES - roarTime;
            int every = Math.max(7, 12 - roarCount);
            if (since > ROAR_GRACE && since % every == 0) hazards.add(spawner.createRoarRock(alt, left(), right()));
            if (roarTime == 0) startCalm();
            return;
        }
        if (calmTime > 0) {
            calmTime--;
            if (calmTime > 30 && calmTime % CALM_EDELWEISS_EVERY == 0) {
                pickups.add(new Edelweiss(spawner.pickupX(left(), right()), -40));
            }
            return;
        }
        rage += ws;
        double frac = rage / RAGE_MAX;
        if (frac > 0.75 && !rumbled) {
            rumbled = true;
            sound.playSFX("rumble");
        }
        if (frac > 0.75 && tick % 45 == 0) shake = Math.max(shake, 3);
        if (rage >= RAGE_MAX) startRoar();
    }

    private void startRoar() {
        roarCount++;
        roarTime = ROAR_FRAMES;
        shake = 20;
        banner("THE MOUNTAIN ROARS!", "BRACE YOURSELF", 120);
        sound.playSFX("roar");
    }

    private void startCalm() {
        roarsSurvived++;
        rage = 0;
        rumbled = false;
        calmTime = CALM_FRAMES;
        banner("THE MOUNTAIN RESTS", "GRAB THE EDELWEISS!", 140);
        sound.playSFX("unlock");
    }

    private void banner(String title, String sub, int frames) {
        bannerTitle = title;
        bannerSub = sub;
        bannerTime = frames;
    }

    // ------------------------------------------------- called by game objects

    /** Something hit the goat: the helmet blocks it, or a heart is lost. */
    public void hurtPlayer() {
        noHitFrames = 0;
        shake = 16;
        burst(player.centerX(), player.getY() + Player.HEIGHT, new int[]{0x8a6a4a, 0xa8744a, 0xd3b48c}, 18, 5);
        switch (player.takeHit()) {
            case BLOCKED_BY_HELMET -> {
                sound.playSFX("shield");
                burst(player.centerX(), player.getY(), new int[]{0xffc93c, 0xfff3b0}, 14, 5);
                floatText(player.centerX(), player.getY() - 10, "HELMET SAVED YOU!", 0xffd23f);
            }
            case LOST_HEART -> sound.playSFX("hit");
            case OUT_OF_HEARTS -> {
                sound.playSFX("hit");
                endGame();
            }
        }
    }

    private void endGame() {
        setState(GameState.GAME_OVER);
        inputX = inputY = 0;
        int score = score();
        int alt = altitude();
        List<Skin> lockedBefore = new ArrayList<>();
        for (Skin s : Skin.values()) if (!s.goal.isMet(save)) lockedBefore.add(s);
        newBest = score > save.bestScore();
        save.recordRun(score, alt, edelweissCount, dashCount, roarsSurvived);
        for (Skin s : lockedBefore) if (s.goal.isMet(save)) newSkins.add(s);
        String[] quips = newBest ? NEW_BEST_QUIPS : GAME_OVER_QUIPS;
        quip = quips[rand.nextInt(quips.length)];
        sound.playSFX("bleat");
        if (!newSkins.isEmpty()) sound.playSFX("unlock");
    }

    public void addBonus(int points) {
        bonus += points;
    }

    /** Counts an edelweiss toward the COZY skin. */
    public void countEdelweiss() {
        edelweissCount++;
    }

    /** A rock only just missed the goat. */
    public void awardClutch(double x, double y) {
        int pts = hasEffect(CrateEffect.DOUBLE_POINTS) ? 2 * CLUTCH_POINTS : CLUTCH_POINTS;
        bonus += pts;
        clutchCount++;
        sound.playSFX("dash");
        floatText(x, y, "CLUTCH! +" + pts, 0x7fffd4);
    }

    public void startSlowMotion() {
        slowmo = SLOWMO_FRAMES;
    }

    /** Starts a timed crate effect, replacing any that is running. */
    public void startCrateEffect(CrateEffect effect) {
        crateEffect = effect;
        crateTime = effect.frames;
    }

    /** True while the given timed crate effect is active. */
    public boolean hasEffect(CrateEffect effect) {
        return crateEffect == effect;
    }

    /** Plays a rock's rumble, at most every 25 frames unless always is set. */
    public void rumble(boolean always) {
        if (always || tick - lastRumble > 25) {
            sound.playSFX("rumble");
            lastRumble = tick;
        }
    }

    public void sound(String name) {
        sound.playSFX(name);
    }

    public void shake(int amount) {
        shake = Math.max(shake, amount);
    }

    public void addParticle(Particle p) {
        particles.add(p);
    }

    public void floatText(double x, double y, String text, int color) {
        particles.add(Particle.text(x, y, text, color));
    }

    /** A spray of n square particles in random directions. */
    public void burst(double x, double y, int[] colors, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double a = rand.nextDouble() * Math.PI * 2;
            double v = speed * (0.4 + rand.nextDouble());
            particles.add(new Particle(x, y, Math.cos(a) * v, Math.sin(a) * v - 2, 30 + rand.nextInt(20),
                    colors[rand.nextInt(colors.length)], 4 + 4 * rand.nextInt(2), true));
        }
    }

    public boolean isOnIce() {
        Point feet = new Point(player.centerX(), (int) player.getY() + Player.HEIGHT - 8);
        for (IcePatch ice : icePatches) if (ice.contains(feet)) return true;
        return false;
    }

    // ------------------------------------------------------- adding objects

    public void addHazard(Hazard h) {
        hazards.add(h);
    }

    public void addWarning(Warning w) {
        warnings.add(w);
    }

    public void addPickup(Pickup p) {
        pickups.add(p);
    }

    public void addIcePatch(IcePatch ice) {
        icePatches.add(ice);
    }

    /** False if a new rock here would land on top of one already warned or falling. */
    public boolean hasRoomFor(Rock rock) {
        double x = rock.getX();
        int w = rock.getWidth(), h = rock.getHeight();
        for (Warning wn : warnings) {
            Hazard other = wn.getHazard();
            if (other instanceof Rock && Math.abs(other.getX() - x) < Math.max(w, other.getWidth()) + 20) return false;
        }
        for (Hazard other : hazards) {
            if (other instanceof Rock && other.getY() < h + 40 && Math.abs(other.getX() - x) < w + 20) return false;
        }
        return true;
    }

    // -------------------------------------------------------------- getters

    public Player getPlayer() {
        return player;
    }

    public List<Hazard> getHazards() {
        return Collections.unmodifiableList(hazards);
    }

    public List<Pickup> getPickups() {
        return Collections.unmodifiableList(pickups);
    }

    public List<Warning> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    /** Everything on the cliff, in drawing order (back to front). */
    public List<GameObject> drawList() {
        List<GameObject> all = new ArrayList<>(icePatches);
        all.addAll(pickups);
        all.addAll(hazards);
        if (state != GameState.GAME_OVER) all.add(player);
        all.addAll(particles);
        return all;
    }

    public int altitude() {
        return (int) (climbed / 10);
    }

    public int score() {
        return (int) (climbed + climbBonus) + bonus;
    }

    public int left() {
        return MountainArt.playLeft(width);
    }

    public int right() {
        return MountainArt.playRight(width);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int tick() {
        return tick;
    }

    public Random random() {
        return rand;
    }

    public int getBiome() {
        return biome;
    }

    public int getCountdown() {
        return countdown;
    }

    public int getGoTime() {
        return goTime;
    }

    public boolean isDashUsed() {
        return dashUsed;
    }

    public int getSlowMotion() {
        return slowmo;
    }

    public CrateEffect getCrateEffect() {
        return crateEffect;
    }

    public int getCrateTime() {
        return crateTime;
    }

    public double getRage() {
        return rage;
    }

    public int getRoarTime() {
        return roarTime;
    }

    public int getCalmTime() {
        return calmTime;
    }

    public String getBannerTitle() {
        return bannerTitle;
    }

    public String getBannerSub() {
        return bannerSub;
    }

    public int getBannerTime() {
        return bannerTime;
    }

    /** Dust, sparks and other particles still on screen. */
    public int getParticleCount() {
        return particles.size();
    }

    public int getShake() {
        return shake;
    }

    public double getScroll() {
        return scroll;
    }

    public boolean isNewBest() {
        return newBest;
    }

    /** Skins this run unlocked (empty if none). */
    public List<Skin> getNewSkins() {
        return Collections.unmodifiableList(newSkins);
    }

    /** A random line for the game-over screen. */
    public String getQuip() {
        return quip;
    }

    public int getClutchCount() {
        return clutchCount;
    }

    public int getDashCount() {
        return dashCount;
    }

    public int getRoarsSurvived() {
        return roarsSurvived;
    }

    public int getNoHitFrames() {
        return noHitFrames;
    }
}
