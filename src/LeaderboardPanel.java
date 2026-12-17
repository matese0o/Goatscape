import java.awt.*;
import java.util.List;
import javax.swing.SwingUtilities;

/** High scores: the world's top 10 from the online board, and this computer's top 10. */
public class LeaderboardPanel extends ScreenPanel {
    private static final int VW = 900, VH = 704;
    private static final int COL_W = 380, LEFT = 50, RIGHT = VW - 50 - COL_W;

    private final PixelButton backBtn;
    private final List<ScoreEntry> local = Save.get().highScores();
    /** The world board: null while loading or if it can't be reached. */
    private volatile List<ScoreEntry> world;
    private volatile String worldNote;

    public LeaderboardPanel(GameFrame frame, MusicManager music) {
        super(frame, music, VW, VH);
        backBtn = addButton(new PixelButton("BACK", PixelButton.Style.GREEN, PixelButton.Icon.BACK, 30f), 240, 60);
        backBtn.addActionListener(e -> back());

        Leaderboard board = Leaderboard.get();
        if (!board.isConfigured()) {
            worldNote = "NOT CONNECTED";
        } else {
            worldNote = "LOADING...";
            board.top(Save.TABLE_SIZE).thenAccept(list -> SwingUtilities.invokeLater(() -> {
                world = list;
                worldNote = list == null ? "OFFLINE - TRY AGAIN LATER" : list.isEmpty() ? "NO SCORES YET - BE FIRST!" : null;
                repaint();
            }));
        }
    }

    @Override
    protected void layoutButtons() {
        place(backBtn, (VW - 240) / 2, 636);
    }

    @Override
    protected void paintContent(Graphics2D g) {
        MountainArt.drawPanel(g, 0, 0, VW, 620);
        g.setFont(Fonts.get(64f));
        center(g, "HIGH SCORES", VW / 2, 66, Color.WHITE);

        table(g, "WORLD", LEFT, world, worldNote);
        table(g, "THIS COMPUTER", RIGHT, local, local.isEmpty() ? "NO SCORES YET - GO CLIMB!" : null);
    }

    private void table(Graphics2D g, String title, int x, List<ScoreEntry> rows, String note) {
        g.setFont(Fonts.get(34f));
        center(g, title, x + COL_W / 2, 124, GOLD);
        g.setFont(Fonts.get(20f));
        text(g, "#", x + 6, 156, MUTED);
        text(g, "NAME", x + 52, 156, MUTED);
        right(g, "SCORE", x + 270, 156, MUTED);
        right(g, "HEIGHT", x + COL_W - 6, 156, MUTED);
        g.setColor(new Color(170, 195, 220, 90));
        g.fillRect(x, 164, COL_W, 2);

        if (note != null || rows == null) {
            g.setFont(Fonts.get(24f));
            center(g, note == null ? "" : note, x + COL_W / 2, 230, SOFT);
            return;
        }
        int y = 200;
        for (int i = 0; i < rows.size() && i < Save.TABLE_SIZE; i++) {
            ScoreEntry e = rows.get(i);
            Color c = i == 0 ? GOLD : i < 3 ? Color.WHITE : SOFT;
            g.setFont(Fonts.get(i < 3 ? 32f : 28f));
            text(g, String.valueOf(i + 1), x + 6, y, MUTED);
            text(g, e.initials, x + 52, y, c);
            right(g, String.valueOf(e.score), x + 270, y, c);
            right(g, e.altitude + " m", x + COL_W - 6, y, SOFT);
            y += 41;
        }
    }

    private static void right(Graphics2D g, String s, int x, int y, Color c) {
        text(g, s, x - g.getFontMetrics().stringWidth(s), y, c);
    }
}
