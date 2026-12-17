import java.awt.Dimension;
import java.awt.Image;
import java.awt.Taskbar;
import java.net.URL;
import javax.swing.*;

public class GameFrame extends JFrame {

    private static final int START_SIZE = 700;

    private MusicManager music;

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

        // Start with menu panel
        setContentPane(new MenuPanel(this, music));

        setVisible(true);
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
        setContentPane(panel);
        revalidate();
        repaint();
        SwingUtilities.invokeLater(panel::requestFocusInWindow);
    }

    public MusicManager getMusicManager() {
        return music;
    }
}
