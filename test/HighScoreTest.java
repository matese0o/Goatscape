import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Arcade high scores: initials entry, this computer's table, and the online board's JSON (no network). */
class HighScoreTest {
    private Save save;

    @BeforeEach
    void setUp() {
        save = TestSupport.freshSave();
    }

    @Test
    @DisplayName("Initials are always three capital letters")
    void cleanInitials() {
        assertEquals("ABC", new ScoreEntry("abc", 1, 1, null).initials);
        assertEquals("XAA", new ScoreEntry("x", 1, 1, null).initials);
        assertEquals("ABC", new ScoreEntry("A1B-C!D", 1, 1, null).initials);
        assertEquals("AAA", new ScoreEntry(null, 1, 1, null).initials);
    }

    @Test
    @DisplayName("Initials entry: arrows wrap A and Z, typing moves the cursor on")
    void initialsEntry() {
        InitialsEntry e = new InitialsEntry("AAA");
        e.down();
        assertEquals("ZAA", e.text());
        e.up();
        assertEquals("AAA", e.text());
        e.type('g');
        e.type('o');
        e.type('t');
        e.type('x');                // already on the last letter: replaces it
        e.type('7');                // ignored
        assertEquals("GOX", e.text());
        assertEquals(2, e.cursor());
        e.left();
        e.left();
        e.left();
        assertEquals(0, e.cursor());
    }

    @Test
    @DisplayName("Initials entry: a first-time player starts blank and must choose all three letters")
    void initialsMustBeEntered() {
        InitialsEntry e = new InitialsEntry("");
        assertEquals("___", e.text());
        assertFalse(e.isComplete());
        e.type('m');
        e.type('a');
        assertFalse(e.isComplete());
        e.up();                     // a blank goes to A
        assertEquals("MAA", e.text());
        assertTrue(e.isComplete());
        assertTrue(new InitialsEntry("GOT").isComplete()); // last time's initials are offered whole
    }

    @Test
    @DisplayName("The table keeps the best 10, best first, and says where a score landed")
    void tableKeepsBestTen() {
        for (int i = 1; i <= 10; i++) save.addHighScore(new ScoreEntry("AAA", i * 100, i, "CLASSIC"));
        assertFalse(save.qualifies(100));
        assertTrue(save.qualifies(101));

        assertEquals(1, save.addHighScore(new ScoreEntry("TOP", 5000, 400, "GOLDEN")));
        assertEquals(0, save.addHighScore(new ScoreEntry("LOW", 50, 1, "CLASSIC")));

        List<ScoreEntry> t = save.highScores();
        assertEquals(Save.TABLE_SIZE, t.size());
        assertEquals("TOP", t.get(0).initials);
        assertEquals(200, t.get(9).score);       // 100 dropped off the bottom
    }

    @Test
    @DisplayName("A score of 0 never makes the table, and a reset clears it")
    void zeroAndReset() {
        assertFalse(save.qualifies(0));
        assertTrue(save.qualifies(1));
        save.addHighScore(new ScoreEntry("ABC", 300, 30, "CLASSIC"));
        save.setInitials("abc");
        save.resetProgress();
        assertTrue(save.highScores().isEmpty());
        assertEquals("ABC", save.initials());     // initials are a preference, kept
    }

    @Test
    @DisplayName("Scores go to the online board as a flat JSON row")
    void toJson() {
        assertEquals("{\"initials\":\"GOT\",\"score\":1234,\"altitude\":321,\"skin\":\"GOLDEN\"}",
                Leaderboard.toJson(new ScoreEntry("got", 1234, 321, "GOLDEN")));
    }

    @Test
    @DisplayName("The online board's answer is read, and bad rows are skipped")
    void parse() {
        String json = "[{\"initials\":\"AAA\",\"score\":900,\"altitude\":90,\"skin\":\"CLASSIC\"},"
                + " {\"initials\": \"BBB\", \"score\": 800, \"altitude\": 80, \"skin\": null},"
                + "{\"score\":700}]";
        List<ScoreEntry> list = Leaderboard.parse(json);
        assertEquals(2, list.size());
        assertEquals("AAA", list.get(0).initials);
        assertEquals(800, list.get(1).score);
        assertEquals("CLASSIC", list.get(1).skin);
        assertTrue(Leaderboard.parse("not json").isEmpty());
        assertTrue(Leaderboard.parse(null).isEmpty());
    }

    @Test
    @DisplayName("Without a URL and key the board stays offline and never blocks")
    void offline() throws Exception {
        Leaderboard board = new Leaderboard("");
        assertFalse(board.isConfigured());
        assertFalse(board.submit(new ScoreEntry("ABC", 1, 1, "CLASSIC")).get());
        assertNull(board.top(10).get());
        assertTrue(new Leaderboard("https://goatscape.dcism.org/").isConfigured());
    }
}
