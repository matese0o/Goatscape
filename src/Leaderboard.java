import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The online high-score board: the Goatscape website's {@code api/scores.php},
 * which keeps the scores in a MySQL/MariaDB database (see {@code server/}).
 * It is reached with Java's built-in HTTP client.
 *
 * The website address comes from {@code assets/leaderboard.properties}.
 * When it is blank, or the computer is offline, the game keeps working and
 * only this computer's table is used. Every call runs in the background, so
 * the game never waits for the network.
 *
 * Singleton: the whole game shares one instance, from {@link #get()}.
 */
public final class Leaderboard {
    private static final Duration TIMEOUT = Duration.ofSeconds(6);
    private static Leaderboard instance;

    private static final String API = "/api/scores.php";

    private final String url;   // the website, e.g. https://goatscape.dcism.org
    private HttpClient http;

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
        HttpRequest req = request(API)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(toJson(e)))
                .build();
        return client().sendAsync(req, HttpResponse.BodyHandlers.discarding())
                .thenApply(r -> r.statusCode() / 100 == 2)
                .exceptionally(ex -> false);
    }

    /** The best {@code n} scores in the world, best first. Completes with null if the board can't be reached. */
    public CompletableFuture<List<ScoreEntry>> top(int n) {
        if (!isConfigured()) return CompletableFuture.completedFuture(null);
        HttpRequest req = request(API + "?limit=" + n).GET().build();
        return client().sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> r.statusCode() / 100 == 2 ? parse(r.body()) : null)
                .exceptionally(ex -> null);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(url + path))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .header("User-Agent", "Goatscape");
    }

    private synchronized HttpClient client() {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        return http;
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
