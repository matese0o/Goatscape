import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The online high-score board: the Goatscape website's {@code api/scores.php},
 * which keeps the scores in a MySQL/MariaDB database (see {@code server/}).
 * It is reached with {@link HttpURLConnection}, which also works when the game
 * runs in a web browser (CheerpJ sends it through the browser's own fetch).
 *
 * The website address comes from {@code assets/leaderboard.properties}.
 * When it is blank, or the computer is offline, the game keeps working and
 * only this computer's table is used. Every call runs in the background, so
 * the game never waits for the network.
 *
 * Singleton: the whole game shares one instance, from {@link #get()}.
 */
public final class Leaderboard {
    private static final int TIMEOUT_MS = 6000;
    /** One background thread for all network calls; it never keeps the game from closing. */
    private static final ExecutorService NET = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "leaderboard");
        t.setDaemon(true);
        return t;
    });
    private static Leaderboard instance;

    private static final String API = "/api/scores.php";

    private final String url;   // the website, e.g. https://goatscape.dcism.org

    Leaderboard(String url) {
        this.url = url == null ? "" : url.trim().replaceAll("/+$", "");
    }

    /** The one shared instance, configured from {@code assets/leaderboard.properties}. */
    public static synchronized Leaderboard get() {
        if (instance == null) {
            Properties p = new Properties();
            try (InputStream in = Leaderboard.class.getResourceAsStream("/assets/leaderboard.properties")) {
                if (in != null) p.load(in);
            } catch (Exception e) {
                // No settings: the board stays offline.
            }
            instance = new Leaderboard(p.getProperty("url"));
        }
        return instance;
    }

    /** True when a website address is set. */
    public boolean isConfigured() {
        return url.startsWith("https://") || url.startsWith("http://");
    }

    /** Sends one score. Completes with true if the board accepted it, false otherwise. */
    public CompletableFuture<Boolean> submit(ScoreEntry e) {
        if (!isConfigured()) return CompletableFuture.completedFuture(false);
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpURLConnection c = open(API);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = c.getOutputStream()) {
                    out.write(toJson(e).getBytes(StandardCharsets.UTF_8));
                }
                int status = c.getResponseCode();
                c.disconnect();
                return status / 100 == 2;
            } catch (Exception ex) {
                return false;
            }
        }, NET);
    }

    /** The best {@code n} scores in the world, best first. Completes with null if the board can't be reached. */
    public CompletableFuture<List<ScoreEntry>> top(int n) {
        if (!isConfigured()) return CompletableFuture.completedFuture(null);
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpURLConnection c = open(API + "?limit=" + n);
                if (c.getResponseCode() / 100 != 2) return null;
                try (InputStream in = c.getInputStream()) {
                    return parse(readAll(in));
                } finally {
                    c.disconnect();
                }
            } catch (Exception ex) {
                return null;
            }
        }, NET);
    }

    private HttpURLConnection open(String path) throws Exception {
        HttpURLConnection c = (HttpURLConnection) URI.create(url + path).toURL().openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setUseCaches(false);
        c.setRequestProperty("Accept", "application/json");
        return c;
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        for (int k; (k = in.read(chunk)) > 0; ) buf.write(chunk, 0, k);
        return buf.toString(StandardCharsets.UTF_8.name());
    }

    // ------------------------------------------------------------------ JSON

    /** The row the board stores. Initials are A to Z and skins are enum names, so nothing needs escaping. */
    static String toJson(ScoreEntry e) {
        return "{\"initials\":\"" + e.initials + "\",\"score\":" + e.score
                + ",\"altitude\":" + e.altitude + ",\"skin\":\"" + e.skin.replaceAll("[^A-Z_]", "") + "\"}";
    }

    private static final Pattern OBJECT = Pattern.compile("\\{[^{}]*\\}");

    /** Reads the board's answer: a JSON array of flat rows. Rows it can't read are skipped. */
    static List<ScoreEntry> parse(String json) {
        if (json == null) return Collections.emptyList();
        List<ScoreEntry> list = new ArrayList<>();
        Matcher m = OBJECT.matcher(json);
        while (m.find()) {
            String o = m.group();
            String initials = string(o, "initials");
            Integer score = number(o, "score");
            if (initials == null || score == null) continue;
            Integer alt = number(o, "altitude");
            list.add(new ScoreEntry(initials, score, alt == null ? 0 : alt, string(o, "skin")));
        }
        return list;
    }

    private static String string(String obj, String field) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]*)\"").matcher(obj);
        return m.find() ? m.group(1) : null;
    }

    private static Integer number(String obj, String field) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*(-?\\d+)").matcher(obj);
        try {
            return m.find() ? Integer.valueOf(m.group(1)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
