/**
 * Arcade-style initials entry: three letters, one cursor. Up and down change
 * the letter under the cursor, left and right move it, and typing a letter
 * sets it and moves on.
 *
 * A first-time player starts with three blanks, and the score is only saved
 * once all three letters are filled in, so the high scores only hold runs
 * where the player really entered initials. A returning player starts with
 * the initials they used last time.
 */
public class InitialsEntry {
    /** Shown for a letter not chosen yet. */
    public static final char BLANK = '_';

    private final char[] letters;
    private int cursor;

    /** Starts from the given initials, or blank if there aren't three letters to start from. */
    public InitialsEntry(String start) {
        String clean = start == null ? "" : start.toUpperCase().replaceAll("[^A-Z]", "");
        letters = clean.length() == 3 ? clean.toCharArray() : new char[]{BLANK, BLANK, BLANK};
    }

    public void up() {
        char c = letters[cursor];
        letters[cursor] = c == BLANK || c == 'Z' ? 'A' : (char) (c + 1);
    }

    public void down() {
        char c = letters[cursor];
        letters[cursor] = c == BLANK || c == 'A' ? 'Z' : (char) (c - 1);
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

    /** True once all three letters are chosen: only then can the score be saved. */
    public boolean isComplete() {
        for (char c : letters) if (c == BLANK) return false;
        return true;
    }

    public int cursor() {
        return cursor;
    }

    public String text() {
        return new String(letters);
    }
}
