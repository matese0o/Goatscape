import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Draws everything on top of the cliff: score panel, hearts, dash and rage
 * meters, banners, the briefing card, the countdown and the pause and
 * game-over overlays. It only reads the {@link GameSession}; it never changes it.
 */
public class HudRenderer {
    public static final int BRIEF_W = 680, BRIEF_H = 430;

    private static final BufferedImage HEART = MountainArt.sprite(new String[]{
        ".KK.KK.",
        "KRWKRRK",
        "KRRRRRK",
        ".KRRRK.",
        "..KRK..",
        "...K...",
    }, "KRW", 0x3a0d14, 0xe8414f, 0xffb3b8);
    private static final BufferedImage HEART_EMPTY = MountainArt.sprite(new String[]{
        ".KK.KK.",
        "KRRKRRK",
        "KRRRRRK",
        ".KRRRK.",
        "..KRK..",
        "...K...",
    }, "KR", 0x3a0d14, 0x5a3038);

    // Sample sprites for the briefing card, built on first use.
    private Rock briefRock, briefBoulder;
    private IcePatch briefIce;

    /** Top of the briefing card, so the panel can place the START button under it. */
    public static int briefingTop(int height) {
        return Math.max(10, (height - BRIEF_H - 100) / 2);
    }

    /**
     * The colour washes for the browser version, as ARGB, in drawing order: the
     * same colours as {@link #drawTints} and the REVERSED wash. In the browser a
     * full-screen see-through layer costs about 9 ms a frame, so these are blended
     * into the small background image instead (see MountainArt.drawBackground).
     */
    public static int[] webTints(GameSession s) {
        int[] out = new int[3];
        int n = 0;
        if (s.getSlowMotion() > 0) out[n++] = new Color(90, 170, 255, 34).getRGB();
        if (s.getRoarTime() > 0) {
            out[n++] = new Color(220, 40, 20, 40 + (s.tick() / 4 % 2) * 25).getRGB();
        } else if (s.getRage() > 0 && s.getCalmTime() == 0) {
            int a = (int) (s.getRage() / GameSession.RAGE_MAX * 40);
            if (a > 0) out[n++] = new Color(220, 40, 20, a).getRGB();
        }
        if (s.getCrateEffect() == CrateEffect.REVERSED) out[n++] = new Color(170, 90, 255, 28).getRGB();
        return java.util.Arrays.copyOf(out, n);
    }

    /** Draws the HUD and any overlay for the session's current state. */
    public void render(Graphics2D g, GameSession s, int width, int height) {
        drawTints(g, s, width, height);
        drawHud(g, s, width, height);
        drawRageMeter(g, s);
        GameState state = s.getState();
        if (s.getBannerTime() > 0 && state != GameState.GAME_OVER) drawBanner(g, s, width);
        if (state == GameState.BRIEFING) drawBriefing(g, width, height);
        else if (s.getCountdown() > 0 || s.getGoTime() > 0) drawCountdown(g, s, width, height);

        if (state == GameState.PAUSED) {
            drawOverlay(g, width, height, "PAUSED", null, null, null, null);
        } else if (state == GameState.GAME_OVER) {
            java.util.List<Skin> skins = s.getNewSkins();
            String skinLine = null;
            if (!skins.isEmpty()) {
                skinLine = "NEW SKIN UNLOCKED: " + skins.get(0).label
                        + (skins.size() > 1 ? "  +" + (skins.size() - 1) + " MORE" : "");
            }
            String clutch = s.getClutchCount() > 0 ? "  -  " + s.getClutchCount() + " CLUTCH" : "";
            drawOverlay(g, width, height, "GAME OVER", s.getQuip(),
                    "You reached " + s.altitude() + " m  -  Score " + s.score() + clutch,
                    s.isNewBest() ? "NEW BEST!" : null, skinLine);
        }
    }

    /** Blue wash in slow motion, red as the mountain's rage builds and roars. */
    private void drawTints(Graphics2D g, GameSession s, int width, int height) {
        if (App.isWeb()) return; // blended into the background instead: see webTints
        if (s.getSlowMotion() > 0) {
            g.setColor(new Color(90, 170, 255, 34));
            g.fillRect(0, 0, width, height);
        }
        if (s.getRoarTime() > 0) {
            int a = 40 + (s.tick() / 4 % 2) * 25;
            g.setColor(new Color(220, 40, 20, a));
            g.fillRect(0, 0, width, height);
        } else if (s.getRage() > 0 && s.getCalmTime() == 0) {
            int a = (int) (s.getRage() / GameSession.RAGE_MAX * 40);
            g.setColor(new Color(220, 40, 20, a));
            g.fillRect(0, 0, width, height);
        }
    }

    private void drawHud(Graphics2D g, GameSession s, int width, int height) {
        int px = MountainArt.P;
        Player player = s.getPlayer();
        MountainArt.drawPanel(g, 12, 10, 248, 128);
        g.setFont(Fonts.get(26f));
        MountainArt.drawShadowText(g, "SCORE  " + s.score(), 28, 40, Color.WHITE);
        MountainArt.drawShadowText(g, "ALTITUDE  " + s.altitude() + " m", 28, 66, new Color(255, 214, 102));

        for (int i = 0; i < Player.MAX_LIVES; i++) {
            MountainArt.drawSprite(g, i < player.getLives() ? HEART : HEART_EMPTY, 28 + i * 30, 78, 3);
        }
        if (player.hasHelmet()) MountainArt.drawSprite(g, Helmet.IMAGE, 124, 78, 3);
        if (s.getSlowMotion() > 0) MountainArt.drawSprite(g, Hourglass.IMAGE, 164, 74, 3);

        // Dash cooldown bar.
        double ready = player.dashReadiness();
        g.setFont(Fonts.get(20f));
        MountainArt.drawShadowText(g, "DASH", 28, 124, ready >= 1 ? new Color(0xa4e87a) : Color.WHITE);
        int bx = 76, by = 110, bw = 160, bh = 4 * px;
        g.setColor(new Color(0x0d1826));
        g.fillRect(bx, by, bw, bh);
        g.setColor(ready >= 1 ? new Color(0x6cc24a) : new Color(0x4a8fd6));
        g.fillRect(bx + px / 2, by + px / 2, (int) ((bw - px) * ready), bh - px);
        if (ready >= 1) {
            g.setColor(new Color(0xa4e87a));
            g.fillRect(bx + px / 2, by + px / 2, bw - px, px / 2);
        }

        g.setFont(Fonts.get(20f));
        String pauseText = "ESC  PAUSE";
        int pauseWidth = g.getFontMetrics().stringWidth(pauseText);
        MountainArt.drawPanel(g, width - pauseWidth - 40, 10, pauseWidth + 28, 36);
        MountainArt.drawShadowText(g, pauseText, width - pauseWidth - 26, 35, Color.WHITE);

        if (s.getSlowMotion() > 0) {
            g.setFont(Fonts.get(30f));
            String t = "SLOW-MO  " + (s.getSlowMotion() / 60 + 1);
            int tw = g.getFontMetrics().stringWidth(t);
            MountainArt.drawShadowText(g, t, (width - tw) / 2, height - 30, new Color(0x7fd3ff));
        }

        // Hint until the player has dashed once (or has climbed a little way).
        if (!s.isDashUsed() && s.getCountdown() <= 0 && s.getState() != GameState.GAME_OVER && s.altitude() < 60) {
            g.setFont(Fonts.get(26f));
            String t = "PRESS SPACE TO DASH  -  YOU CAN'T BE HIT WHILE DASHING";
            int tw = g.getFontMetrics().stringWidth(t);
            MountainArt.drawPanel(g, (width - tw) / 2 - 16, height - 76, tw + 32, 38);
            MountainArt.drawShadowText(g, t, (width - tw) / 2, height - 48,
                    (s.tick() / 20 % 2 == 0) ? Color.WHITE : new Color(0x7fd3ff));
        }

        // Active mystery crate effect with its countdown.
        CrateEffect effect = s.getCrateEffect();
        if (effect != null) {
            g.setFont(Fonts.get(26f));
            String t = effect.label + "  " + (s.getCrateTime() / 60 + 1);
            int tw = g.getFontMetrics().stringWidth(t);
            MountainArt.drawPanel(g, (width - tw) / 2 - 16, 10, tw + 32, 38);
            MountainArt.drawShadowText(g, t, (width - tw) / 2, 38, new Color(effect.color));
        }
        if (effect == CrateEffect.REVERSED && !App.isWeb()) {
            g.setColor(new Color(170, 90, 255, 28));
            g.fillRect(0, 0, width, height);
        }
    }

    /** Rage bar under the main HUD panel: fills up, flashes during the roar, drains during the calm. */
    private void drawRageMeter(Graphics2D g, GameSession s) {
        int px = MountainArt.P;
        int x = 12, y = 146, w = 248, h = 44;
        MountainArt.drawPanel(g, x, y, w, h);

        double frac;
        String label;
        Color c;
        if (s.getRoarTime() > 0) {
            frac = 1;
            label = "ROAR!";
            c = (s.tick() / 4 % 2 == 0) ? new Color(0xff5a4a) : new Color(0xffd23f);
        } else if (s.getCalmTime() > 0) {
            frac = s.getCalmTime() / (double) GameSession.CALM_FRAMES;
            label = "CALM";
            c = new Color(0x6cc24a);
        } else {
            frac = Math.min(1, s.getRage() / GameSession.RAGE_MAX);
            label = frac > 0.75 ? "ANGRY" : "RAGE";
            c = new Color(255, Math.max(0, (int) (214 - 140 * frac)), 40);
        }

        g.setFont(Fonts.get(20f));
        MountainArt.drawShadowText(g, label, x + 16, y + 29, Color.WHITE);
        int bx = x + 90, by = y + 14, bw = 140, bh = 4 * px;
        g.setColor(new Color(0x0d1826));
        g.fillRect(bx, by, bw, bh);
        g.setColor(c);
        g.fillRect(bx + px / 2, by + px / 2, (int) ((bw - px) * frac), bh - px);
    }

    private void drawBanner(Graphics2D g, GameSession s, int width) {
        String title = s.getBannerTitle(), sub = s.getBannerSub();
        g.setFont(Fonts.get(56f));
        int tw = g.getFontMetrics().stringWidth(title);
        int w = Math.max(360, tw + 80);
        int x = (width - w) / 2;
        int y = 120;
        MountainArt.drawPanel(g, x, y, w, 110);
        MountainArt.drawShadowText(g, title, (width - tw) / 2, y + 60, Color.WHITE);
        g.setFont(Fonts.get(28f));
        int sw = g.getFontMetrics().stringWidth(sub);
        MountainArt.drawShadowText(g, sub, (width - sw) / 2, y + 94, new Color(255, 214, 102));
    }

    /** The how-to-play card shown after PLAY, before the countdown. */
    private void drawBriefing(Graphics2D g, int width, int height) {
        g.setColor(new Color(10, 22, 38, 150));
        g.fillRect(0, 0, width, height);
        int px = (width - BRIEF_W) / 2;
        int py = briefingTop(height);
        int cx = width / 2;
        Color gold = new Color(255, 214, 102), soft = new Color(225, 235, 245);
        MountainArt.drawPanel(g, px, py, BRIEF_W, BRIEF_H);

        g.setFont(Fonts.get(56f));
        centerText(g, "HOW TO PLAY", cx, py + 62, Color.WHITE);

        // Controls.
        String[][] keys = {{"ARROWS / WASD", "move"}, {"SPACE", "dash - no hits"}, {"ESC", "pause"}};
        for (int i = 0; i < keys.length; i++) {
            int kx = px + BRIEF_W * (2 * i + 1) / 6;
            g.setFont(Fonts.get(28f));
            centerText(g, keys[i][0], kx, py + 108, gold);
            g.setFont(Fonts.get(22f));
            centerText(g, keys[i][1], kx, py + 132, soft);
        }

        g.setColor(new Color(239, 240, 220, 70));
        g.fillRect(px + 30, py + 150, BRIEF_W - 60, 4);

        // Hazards to avoid.
        if (briefRock == null) {
            briefRock = new Rock(0, 0, 40, 36, 0, 0);
            briefBoulder = new Boulder(0, 0, 52, 44, 0, 0);
            briefIce = new IcePatch(0, 0, 60, 36, new Random(4));
        }
        g.setFont(Fonts.get(30f));
        MountainArt.drawShadowText(g, "AVOID", px + 30, py + 202, new Color(0xff8a80));
        int[] ax = {px + 200, px + 320, px + 440, px + 570};
        int iy = py + 178;
        placeRock(g, briefRock, ax[0], iy);
        placeRock(g, briefBoulder, ax[1], iy);
        HelpPanel.drawAvalancheIcon(g, ax[2] - 30, iy + 2);
        briefIce.setPosition(ax[3] - 30, iy + 4);
        briefIce.draw(g, 0);
        String[] avoid = {"ROCKS", "BOULDERS", "AVALANCHES", "ICE"};
        g.setFont(Fonts.get(20f));
        for (int i = 0; i < 4; i++) centerText(g, avoid[i], ax[i], py + 246, soft);

        // Pickups to grab.
        g.setFont(Fonts.get(30f));
        MountainArt.drawShadowText(g, "GRAB", px + 30, py + 302, new Color(0xa4e87a));
        int[] gx = {px + 230, px + 390, px + 550};
        BufferedImage[] imgs = {Edelweiss.IMAGE, Helmet.IMAGE, Hourglass.IMAGE};
        String[] grab = {"+250 POINTS", "BLOCKS 1 HIT", "SLOW MOTION"};
        for (int i = 0; i < 3; i++) {
            BufferedImage img = imgs[i];
            MountainArt.drawSprite(g, img, gx[i] - img.getWidth() * 2, py + 270 + (36 - img.getHeight() * 4) / 2, 4);
            g.setFont(Fonts.get(20f));
            centerText(g, grab[i], gx[i], py + 334, soft);
        }

        g.setColor(new Color(239, 240, 220, 70));
        g.fillRect(px + 30, py + 352, BRIEF_W - 60, 4);
        g.setFont(Fonts.get(26f));
        centerText(g, "Watch the flashing signs at the top - rocks drop there.", cx, py + 386, Color.WHITE);
        g.setFont(Fonts.get(22f));
        centerText(g, "3 hearts. Climb as high as you can!     ENTER = START", cx, py + 414, gold);
    }

    private static void placeRock(Graphics2D g, Rock r, int cx, int y) {
        r.setPosition(cx - r.getWidth() / 2.0, y + (44 - r.getHeight()) / 2.0);
        r.draw(g, 0);
    }

    private static void centerText(Graphics2D g, String text, int cx, int y, Color c) {
        MountainArt.drawShadowText(g, text, cx - g.getFontMetrics().stringWidth(text) / 2, y, c);
    }

    private void drawCountdown(Graphics2D g, GameSession s, int width, int height) {
        int countdown = s.getCountdown();
        int step = GameSession.COUNTDOWN_STEP;
        String big = countdown > 0 ? String.valueOf((countdown + step - 1) / step) : "CLIMB!";
        float size = countdown > 0 ? 180f - (step - 1 - (countdown - 1) % step) * 0.8f : 130f;
        g.setFont(Fonts.get(size));
        int bw = g.getFontMetrics().stringWidth(big);
        int cy = height / 2 - 20;
        MountainArt.drawShadowText(g, big, (width - bw) / 2, cy,
                countdown > 0 ? Color.WHITE : new Color(0xa4e87a));
        if (countdown > 0) {
            g.setFont(Fonts.get(28f));
            String hint = "ARROWS / WASD TO MOVE    SPACE TO DASH = NO HITS";
            int hw = g.getFontMetrics().stringWidth(hint);
            MountainArt.drawPanel(g, (width - hw) / 2 - 20, cy + 36, hw + 40, 44);
            MountainArt.drawShadowText(g, hint, (width - hw) / 2, cy + 67, Color.WHITE);
        }
    }

    /** The arcade initials card, where the PLAY AGAIN and MENU buttons go once it is done. */
    public void drawInitialsEntry(Graphics2D g, InitialsEntry e, int tick, int width, int height) {
        int w = 460, h = 196;
        int x = (width - w) / 2, y = height / 2 + 4;
        MountainArt.drawPanel(g, x, y, w, h);
        Color gold = new Color(255, 214, 102);
        centerText(g, "NEW HIGH SCORE!", 30f, width / 2, y + 38, gold);
        centerText(g, "ENTER YOUR INITIALS", 22f, width / 2, y + 64, new Color(225, 235, 245));

        String letters = e.text();
        int gap = 84, lx = width / 2 - gap;
        for (int i = 0; i < 3; i++) {
            int cx = lx + i * gap;
            boolean on = i == e.cursor();
            char ch = letters.charAt(i);
            if (ch == InitialsEntry.BLANK) {
                // A letter still to choose: a dim dash.
                g.setColor(new Color(170, 195, 220, on ? 200 : 110));
                g.fillRect(cx - 18, y + 118, 36, 8);
            } else {
                centerText(g, String.valueOf(ch), 72f, cx, y + 134, on ? Color.WHITE : new Color(170, 195, 220));
            }
            if (on) {
                // Blinking underline and little up/down arrows on the letter being changed.
                if ((tick / 20) % 2 == 0) {
                    g.setColor(gold);
                    g.fillRect(cx - 22, y + 142, 44, 6);
                }
                g.setColor(gold);
                for (int r = 0; r < 4; r++) {
                    g.fillRect(cx - 2 - r * 2, y + 76 + r * 2, 4 + r * 4, 2);
                    g.fillRect(cx - 2 - r * 2, y + 160 - r * 2, 4 + r * 4, 2);
                }
            }
        }
        centerText(g, e.isComplete() ? "TYPE OR ARROWS  -  ENTER SAVE  -  ESC SKIP"
                        : "TYPE 3 LETTERS TO SAVE  -  ESC SKIP", 20f, width / 2, y + 186, new Color(170, 195, 220));
    }

    /** One line under the buttons saying where the run landed. */
    public void drawBoardStatus(Graphics2D g, String status, int width, int height) {
        g.setFont(Fonts.get(24f));
        int w = g.getFontMetrics().stringWidth(status) + 40;
        int y = height / 2 + 10 + 2 * 64 + 14 + 16;
        MountainArt.drawPanel(g, (width - w) / 2, y, w, 40);
        centerText(g, status, 24f, width / 2, y + 28, new Color(255, 214, 102));
    }

    private static void centerText(Graphics2D g, String s, float size, int cx, int y, Color c) {
        g.setFont(Fonts.get(size));
        MountainArt.drawShadowText(g, s, cx - g.getFontMetrics().stringWidth(s) / 2, y, c);
    }

    private void drawOverlay(Graphics2D g, int width, int height, String title, String quip, String line,
            String badge, String badge2) {
        g.setColor(new Color(10, 22, 38, 160));
        g.fillRect(0, 0, width, height);

        g.setFont(Fonts.get(28f));
        int lineW = line == null ? 0 : g.getFontMetrics().stringWidth(line);
        int panelW = Math.max(520, lineW + 60);
        int panelH = 110 + (quip != null ? 40 : 0) + (line != null ? 46 : 0)
                + (badge != null ? 38 : 0) + (badge2 != null ? 38 : 0);
        int panelX = (width - panelW) / 2;
        int panelY = height / 2 - 16 - panelH;
        MountainArt.drawPanel(g, panelX, panelY, panelW, panelH);

        g.setFont(Fonts.get(64f));
        int tw = g.getFontMetrics().stringWidth(title);
        MountainArt.drawShadowText(g, title, (width - tw) / 2, panelY + 72, Color.WHITE);
        int y = panelY + 72;
        if (quip != null) {
            y += 40;
            g.setFont(Fonts.get(34f));
            int qw = g.getFontMetrics().stringWidth(quip);
            MountainArt.drawShadowText(g, quip, (width - qw) / 2, y, new Color(0x7fffd4));
        }
        if (line != null) {
            y += 42;
            g.setFont(Fonts.get(28f));
            int lw = g.getFontMetrics().stringWidth(line);
            MountainArt.drawShadowText(g, line, (width - lw) / 2, y, new Color(225, 235, 245));
        }
        g.setFont(Fonts.get(30f));
        for (String b : new String[]{badge, badge2}) {
            if (b == null) continue;
            y += 38;
            int bw = g.getFontMetrics().stringWidth(b);
            MountainArt.drawShadowText(g, b, (width - bw) / 2, y, new Color(255, 214, 102));
        }
    }
}
