import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.swing.*;

/**
 * The game screen: the controller and window for one {@link GameSession}.
 * It runs the 60 fps timer, turns key presses into session input, shows the
 * right buttons for the current {@link GameState}, and draws the cliff, every
 * {@link GameObject}, and the {@link HudRenderer} on top.
 */
public class GamePanel extends JPanel implements ActionListener, KeyListener {

    private static final int BUTTON_W = 260;
    /** One game step: the original 16 ms timer, so the game runs at the same speed as before. */
    private static final long STEP_NS = 16_000_000L;
    /** Most steps to catch up in one frame, so a long stall never fast-forwards the game. */
    private static final int MAX_STEPS = 4;
    private static final int BUTTON_H = 64;

    private final GameFrame frame;
    private final MusicManager music;
    private final Timer timer;
    private final Random shakeRand = new Random();
    private final GameSession session;
    private final HudRenderer hud = new HudRenderer();
    private GameState shownState;
    private long lastTick;   // System.nanoTime() of the previous timer tick
    private long lag;        // game time owed, in nanoseconds

    private boolean movingLeft, movingRight, movingUp, movingDown;

    private static final int[] NO_TINTS = {};
    /** Browser only: the last still frame, reused while nothing moves (see paintComponent). */
    private BufferedImage still;
    private GameState stillState;

    /** Arcade initials entry, shown at game over when the run makes the high-score table. */
    private InitialsEntry initials;
    /**
     * Keys held down when the game ended (say, an arrow or D for moving). They
     * keep repeating, so they are ignored by the initials entry until they are
     * let go; otherwise they would move the cursor or type letters by themselves.
     */
    private final java.util.Set<Integer> heldKeys = new java.util.HashSet<>();
    private final java.util.Set<Integer> blockedKeys = new java.util.HashSet<>();
    private long initialsOpenedAt;
    private static final long INITIALS_GUARD_NS = 400_000_000L;
    /** Where the run landed on the tables, shown under the buttons. */
    private volatile String boardStatus;

    private final PixelButton resumeBtn, playAgainBtn, menuBtn, startBtn;

    /** Starts straight into the countdown (used by PLAY AGAIN). */
    public GamePanel(GameFrame frame, MusicManager music) {
        this(frame, music, false);
    }

    /** @param showBriefing show the how-to-play card first, with a START button */
    public GamePanel(GameFrame frame, MusicManager music, boolean showBriefing) {
        this.frame = frame;
        this.music = music;
        this.session = new GameSession(Save.get().skin(), music, new Random(), Save.get(), showBriefing);
        this.shownState = session.getState();

        setFocusable(true);
        setLayout(null);
        addKeyListener(this);

        resumeBtn = button("RESUME", PixelButton.Style.GREEN, PixelButton.Icon.PLAY);
        playAgainBtn = button("PLAY AGAIN", PixelButton.Style.GREEN, PixelButton.Icon.PLAY);
        menuBtn = button("MENU", PixelButton.Style.STONE, PixelButton.Icon.BACK);
        startBtn = new PixelButton("START CLIMB", PixelButton.Style.GREEN, PixelButton.Icon.PLAY, 40f);
        startBtn.setSize(320, 72);
        add(startBtn);
        startBtn.addActionListener(e -> {
            music.playSFX("click.wav");
            session.startCountdown();
        });
        resumeBtn.addActionListener(e -> {
            music.playSFX("click.wav");
            session.togglePause();
        });
        playAgainBtn.addActionListener(e -> {
            music.playSFX("click.wav");
            restart();
        });
        menuBtn.addActionListener(e -> {
            music.playSFX("click.wav");
            leave(new MenuPanel(frame, music));
        });

        timer = new Timer(16, this);
        timer.start();

        SwingUtilities.invokeLater(this::requestFocusInWindow);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent evt) {
                session.resize(getWidth(), getHeight());
                layoutButtons();
                repaint();
            }
        });
    }

    private PixelButton button(String text, PixelButton.Style style, PixelButton.Icon icon) {
        PixelButton b = new PixelButton(text, style, icon, 34f);
        b.setSize(BUTTON_W, BUTTON_H);
        b.setVisible(false);
        add(b);
        return b;
    }

    private void restart() {
        leave(new GamePanel(frame, music));
    }

    /** Stops this panel's game loop and switches to another screen. */
    private void leave(JComponent next) {
        timer.stop();
        frame.showPanel(next);
    }

    /** Shows the buttons that belong to the current state. */
    private void layoutButtons() {
        GameState state = session.getState();
        boolean paused = state == GameState.PAUSED;
        boolean over = state == GameState.GAME_OVER;
        startBtn.setVisible(state == GameState.BRIEFING);
        startBtn.setLocation((getWidth() - startBtn.getWidth()) / 2,
                HudRenderer.briefingTop(getHeight()) + HudRenderer.BRIEF_H + 18);
        resumeBtn.setVisible(paused);
        boolean buttons = over && initials == null;
        playAgainBtn.setVisible(buttons);
        menuBtn.setVisible(paused || buttons);
        int x = (getWidth() - BUTTON_W) / 2;
        int y = getHeight() / 2 + 10;
        JButton first = over ? playAgainBtn : resumeBtn;
        first.setLocation(x, y);
        menuBtn.setLocation(x, y + BUTTON_H + 14);
    }

    // ------------------------------------------------------------------- loop

    @Override
    public void actionPerformed(ActionEvent e) {
        if (session.width() > 0) runSteps(); // wait until the panel has a size
        GameState state = session.getState();
        if (state != shownState) {
            // Leaving the briefing or a pause: take the keyboard back from the button.
            if (state == GameState.COUNTDOWN || state == GameState.PLAYING) {
                SwingUtilities.invokeLater(this::requestFocusInWindow);
            }
            shownState = state;
            if (state == GameState.GAME_OVER && Save.get().qualifies(session.score())) {
                initials = new InitialsEntry(Save.get().initials()); // cursor on the first letter
                initialsOpenedAt = System.nanoTime();
                blockedKeys.clear();
                blockedKeys.addAll(heldKeys);
            }
            layoutButtons();
        }
        repaint();
    }

    /**
     * Runs the game steps owed since the last tick: normally one. When frames
     * come late (a slow computer, or the browser version), it runs up to
     * {@link #MAX_STEPS} to catch up, so the game keeps its real speed and only
     * the drawing gets less smooth.
     */
    private void runSteps() {
        long now = System.nanoTime();
        if (lastTick == 0) lastTick = now - STEP_NS;
        lag += now - lastTick;
        lastTick = now;
        int steps = (int) Math.max(1, Math.min(MAX_STEPS, lag / STEP_NS));
        for (int i = 0; i < steps; i++) session.update();
        lag = Math.max(-STEP_NS, Math.min(STEP_NS, lag - steps * STEP_NS));
    }

    private void updateInput() {
        session.setInput((movingRight ? 1 : 0) - (movingLeft ? 1 : 0),
                (movingDown ? 1 : 0) - (movingUp ? 1 : 0));
    }

    // ----------------------------------------------------------------- render

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();

        if (App.isWeb() && isStill()) {
            // In the browser a full-screen see-through layer costs about 9 ms a
            // frame, so a frame that isn't moving is drawn once and reused.
            GameState state = session.getState();
            if (still == null || stillState != state
                    || still.getWidth() != getWidth() || still.getHeight() != getHeight()) {
                still = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D sg = still.createGraphics();
                paintScene(sg);
                sg.dispose();
                stillState = state;
            }
            g2d.drawImage(still, 0, 0, null);
        } else {
            still = null;
            paintScene(g2d);
        }

        if (session.getState() == GameState.GAME_OVER) {
            if (initials != null) hud.drawInitialsEntry(g2d, initials, session.tick(), getWidth(), getHeight());
            else if (boardStatus != null) hud.drawBoardStatus(g2d, boardStatus, getWidth(), getHeight());
        }
        g2d.dispose();
    }

    /** Nothing on screen is moving: the briefing card, a pause, or game over once the dust settles. */
    private boolean isStill() {
        GameState state = session.getState();
        return state == GameState.BRIEFING || state == GameState.PAUSED
                || (state == GameState.GAME_OVER && session.getShake() == 0 && session.getParticleCount() == 0);
    }

    /** The cliff, every object, and the HUD with its overlays. */
    private void paintScene(Graphics2D g2d) {
        MountainArt.setBiome(session.getBiome());
        // In the browser, colour washes are blended into the small background image
        // instead of being laid over the whole screen (see HudRenderer.webTints).
        MountainArt.drawBackground(g2d, getWidth(), getHeight(), (int) session.getScroll(),
                App.isWeb() ? HudRenderer.webTints(session) : NO_TINTS);

        int sx = 0, sy = 0;
        int shake = session.getShake();
        if (shake > 0) {
            int m = Math.max(1, shake / 4);
            sx = (shakeRand.nextInt(2 * m + 1) - m) * MountainArt.P;
            sy = (shakeRand.nextInt(2 * m + 1) - m) * MountainArt.P;
        }
        g2d.translate(sx, sy);
        // Polymorphism: every object draws itself, whatever kind it is.
        for (GameObject o : session.drawList()) o.draw(g2d, session.tick());
        g2d.translate(-sx, -sy);

        for (Warning w : session.getWarnings()) w.draw(g2d);

        hud.render(g2d, session, getWidth(), getHeight());
    }

    // ------------------------------------------------------------------ input

    @Override
    public void keyPressed(KeyEvent e) {
        GameState state = session.getState();
        int k = e.getKeyCode();
        heldKeys.add(k);
        if (state == GameState.BRIEFING) {
            if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) {
                music.playSFX("click.wav");
                session.startCountdown();
            }
            return;
        }
        if (state == GameState.GAME_OVER && initials != null) {
            // Ignore keys still held from the run, and anything in the first moment.
            if (blockedKeys.contains(k) || System.nanoTime() - initialsOpenedAt < INITIALS_GUARD_NS) return;
            enterInitials(k);
            return;
        }
        switch (k) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> movingLeft = true;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> movingRight = true;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> movingUp = true;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> movingDown = true;
            case KeyEvent.VK_SPACE -> session.tryDash();
            case KeyEvent.VK_B -> session.scream();
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> {
                if (state != GameState.GAME_OVER) {
                    music.playSFX("click.wav");
                    session.togglePause();
                    shownState = session.getState();
                    layoutButtons();
                    repaint();
                }
            }
            case KeyEvent.VK_ENTER -> {
                if (state == GameState.GAME_OVER) restart();
            }
            default -> { }
        }
        if (state != GameState.GAME_OVER) updateInput();
    }

    /** Keys while typing initials: letters type, arrows change and move, Enter saves, Esc skips. */
    private void enterInitials(int k) {
        if (k >= KeyEvent.VK_A && k <= KeyEvent.VK_Z) {
            initials.type((char) k);
        } else {
            switch (k) {
                case KeyEvent.VK_UP -> initials.up();
                case KeyEvent.VK_DOWN -> initials.down();
                case KeyEvent.VK_LEFT, KeyEvent.VK_BACK_SPACE -> initials.left();
                case KeyEvent.VK_RIGHT -> initials.right();
                case KeyEvent.VK_ENTER -> {
                    if (!initials.isComplete()) return; // all three letters first
                    saveInitials();
                }
                case KeyEvent.VK_ESCAPE -> {
                    initials = null;
                    layoutButtons();
                }
                default -> { return; }
            }
        }
        music.playSFX("click.wav");
        repaint();
    }

    /** Sends the run to the high scores in the background (and keeps it on this computer). */
    private void saveInitials() {
        Save save = Save.get();
        String name = initials.text();
        initials = null;
        save.setInitials(name);
        ScoreEntry entry = new ScoreEntry(name, session.score(), session.altitude(), save.skin().name());
        save.addHighScore(entry);
        Leaderboard board = Leaderboard.get();
        if (board.isConfigured()) {
            boardStatus = name + "  -  SENDING...";
            board.submit(entry).thenAccept(ok -> SwingUtilities.invokeLater(() -> {
                boardStatus = name + (ok ? "  -  ADDED TO THE HIGH SCORES" : "  -  OFFLINE, NOT SENT");
                repaint();
            }));
        } else {
            boardStatus = name + "  -  SAVED";
        }
        layoutButtons();
    }

    @Override
    public void keyReleased(KeyEvent e) {
        heldKeys.remove(e.getKeyCode());
        blockedKeys.remove(e.getKeyCode());
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> movingLeft = false;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> movingRight = false;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> movingUp = false;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> movingDown = false;
            default -> { }
        }
        if (session.getState() != GameState.GAME_OVER) updateInput();
    }

    @Override
    public void keyTyped(KeyEvent e) {}
}
