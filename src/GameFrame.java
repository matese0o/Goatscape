import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.Taskbar;
import java.net.URL;
import javax.swing.*;

public class GameFrame extends JFrame {

    private static final int START_SIZE = 700;

    private MusicManager music;

    /** Fades from the previous screen into the next one. */
    private final Fade fade = new Fade();
    private static final int FADE_MS = 280;

    public GameFrame(String title, MusicManager musicManager) {
        setTitle(title);
        this.music = musicManager;

        setAppIcon();

        // Resizable, with the green button / Ctrl+Cmd+F entering macOS full screen.
        // In the browser the page is the window, so no title bar.
        if (App.isWeb()) setUndecorated(true);

        setResizable(true);
        getRootPane().putClientProperty("apple.awt.fullscreenable", true);
        setMinimumSize(new Dimension(START_SIZE, 760));
        setSize(START_SIZE, 760);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        // Open filling the screen; the game adapts to whatever size the window is.
        // In the browser the page says how big the game is (goatscape.width and
        // goatscape.height): it scales the game down to fit small windows.
        int webW = Integer.getInteger("goatscape.width", 0);
        int webH = Integer.getInteger("goatscape.height", 0);
        if (App.isWeb() && webW > 0 && webH > 0) {
            setBounds(0, 0, Math.max(START_SIZE, webW), Math.max(760, webH));
        } else {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }

        // Start with menu panel, fading in from the dark page colour.
        setContentPane(new MenuPanel(this, music));
        setGlassPane(fade);

        setVisible(true);
        // In the browser the web page's loading screen fades into the menu instead.
        if (!App.isWeb()) fade.start(null, 500);
    }

    /** Uses the Goatscape logo for the window, the Windows taskbar and the macOS Dock. */
    private void setAppIcon() {
        URL url = getClass().getResource("/assets/icon.png");
        if (url == null) return;
        Image icon = new ImageIcon(url).getImage();
        setIconImage(icon);
        if (Taskbar.isTaskbarSupported()
                && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
            Taskbar.getTaskbar().setIconImage(icon);
        }
    }

    /** Switches to another screen and gives it keyboard focus. */
    public void showPanel(JComponent panel) {
        if (App.isWeb()) {
            // The web page fades the screen being left (see WebScreen).
            WebScreen.fadeOut(FADE_MS);
            setContentPane(panel);
            revalidate();
            repaint();
            SwingUtilities.invokeLater(panel::requestFocusInWindow);
            return;
        }
        // A picture of the screen being left, faded out over the new one.
        java.awt.Container old = getContentPane();
        BufferedImage before = null;
        if (old.getWidth() > 0 && old.getHeight() > 0) {
            before = new BufferedImage(old.getWidth(), old.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = before.createGraphics();
            old.paint(g);
            g.dispose();
        }
        setContentPane(panel);
        revalidate();
        repaint();
        fade.start(before, FADE_MS);
        SwingUtilities.invokeLater(panel::requestFocusInWindow);
    }

    /**
     * Glass pane that draws the previous screen (or the dark page colour) on
     * top of the new one, fading it out. It has no mouse listeners, so clicks
     * go straight through to the new screen.
     */
    private static final class Fade extends JComponent {
        private static final Color DARK = new Color(0x0b111c);
        private final Timer timer = new Timer(16, e -> step());
        private BufferedImage picture;
        private long start;
        private int duration;
        private float alpha;

        Fade() {
            setOpaque(false);
        }

        /** Starts fading out the given picture, or the dark colour when it is null. */
        void start(BufferedImage picture, int durationMs) {
            this.picture = picture;
            this.duration = durationMs;
            this.start = System.nanoTime();
            alpha = 1f;
            setVisible(true);
            timer.restart();
            repaint();
        }

        private void step() {
            float t = (System.nanoTime() - start) / 1e6f / duration;
            if (t >= 1f) {
                timer.stop();
                picture = null;
                setVisible(false);
                if (getRootPane() != null) getRootPane().repaint();
                return;
            }
            alpha = 1f - t * t * (3f - 2f * t); // smoothstep: eases in and out
            if (getRootPane() != null) getRootPane().repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (alpha <= 0f) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            if (picture != null) {
                g2.drawImage(picture, 0, 0, null);
            } else {
                g2.setColor(DARK);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
            g2.dispose();
        }
    }

    public MusicManager getMusicManager() {
        return music;
    }
}
