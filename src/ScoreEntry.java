/**
 * One line of a high-score table: three initials, the score, the altitude
 * reached and the goat skin used. Immutable.
 */
public final class ScoreEntry {
    public final String initials;
    public final int score;
    public final int altitude;
    public final String skin;

    public ScoreEntry(String initials, int score, int altitude, String skin) {
        this.initials = cleanInitials(initials);
        this.score = Math.max(0, score);
        this.altitude = Math.max(0, altitude);
        this.skin = skin == null ? Skin.CLASSIC.name() : skin;
    }

    /** Upper-case A to Z only, padded or cut to exactly three letters. */
    static String cleanInitials(String s) {
        StringBuilder b = new StringBuilder();
        if (s != null) {
            for (char c : s.toUpperCase().toCharArray()) {
                if (c >= 'A' && c <= 'Z' && b.length() < 3) b.append(c);
            }
        }
        while (b.length() < 3) b.append('A');
        return b.toString();
    }

    /** Short text form for the local save: {@code ABC:1234:300:CLASSIC}. */
    String encode() {
        return initials + ":" + score + ":" + altitude + ":" + skin;
    }

    /** Reads {@link #encode()} back; returns null if the text is damaged. */
    static ScoreEntry decode(String s) {
        String[] p = s.split(":");
        if (p.length != 4) return null;
        try {
            return new ScoreEntry(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3]);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
