/**
 * Arcade-style initials entry: three letters, one cursor. Up and down change
 * the letter under the cursor, left and right move it, and typing a letter
 * sets it and moves on.
 */
public class InitialsEntry {
    private final char[] letters;
    private int cursor;

    public InitialsEntry(String start) {
        letters = ScoreEntry.cleanInitials(start).toCharArray();
    }

    public void up() {
        letters[cursor] = letters[cursor] == 'Z' ? 'A' : (char) (letters[cursor] + 1);
    }

    public void down() {
        letters[cursor] = letters[cursor] == 'A' ? 'Z' : (char) (letters[cursor] - 1);
    }

    public void left() {
        cursor = Math.max(0, cursor - 1);
    }

    public void right() {
        cursor = Math.min(2, cursor + 1);
    }

    /** Sets the letter under the cursor and moves right; ignores anything but A to Z. */
    public void type(char c) {
        c = Character.toUpperCase(c);
        if (c < 'A' || c > 'Z') return;
        letters[cursor] = c;
        right();
    }

    public int cursor() {
        return cursor;
    }

    public String text() {
        return new String(letters);
    }
}
