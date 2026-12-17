import javax.swing.SwingUtilities;

public class App {

    /**
     * True when the game runs in a web browser (the website's play page starts
     * it with {@code -Dgoatscape.web=true}). There is no window to close there.
     */
    public static boolean isWeb() {
        return Boolean.getBoolean("goatscape.web");
    }

    public static void main(String[] args) {
        // Show "Goatscape" instead of "App" in the macOS menu bar.
        System.setProperty("apple.awt.application.name", "Goatscape");

        SwingUtilities.invokeLater(() -> {
            MusicManager music = MusicManager.getInstance();
            new GameFrame("Goatscape", music);
        });
    }
}
