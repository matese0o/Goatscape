<?php
// Goatscape high-score API.
//
//   GET  /api/scores.php?limit=10   ->  200 [{"initials":"GOT","score":1234,"altitude":120,"skin":"CLASSIC"}, ...]
//   POST /api/scores.php            <-  {"initials":"GOT","score":1234,"altitude":120,"skin":"CLASSIC"}
//                                   ->  201 {"ok":true}, or 400 / 429 / 503 {"error":"..."}
//
// Works on PHP 7.4 and newer, with MySQL/MariaDB or PostgreSQL (DB_DRIVER in the .env file).

header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
header('X-Content-Type-Options: nosniff');

const MAX_POSTS = 20;        // per IP address ...
const WINDOW_MINUTES = 10;   // ... in this many minutes
const SKINS = ['CLASSIC', 'SCARF', 'DRIP', 'SHADOW', 'COZY', 'FROGGY', 'VAPORWAVE', 'GOLDEN'];

function reply(int $status, $body): void
{
    http_response_code($status);
    echo json_encode($body);
    exit;
}

// Any unexpected error (a missing table, a lost connection) answers with plain
// JSON and never shows PHP's own error text to visitors.
ini_set('display_errors', '0');
set_exception_handler(function (Throwable $e): void {
    error_log('Goatscape scores API: ' . $e->getMessage());
    http_response_code(500);
    echo json_encode(['error' => 'server error']);
});

// Database settings come from a .env file (see server/goatscape.env.example).
// The first one found wins: outside the web folder is safest.
function load_env(): ?array
{
    $candidates = [
        dirname(__DIR__, 2) . '/.goatscape.env',   // ~/.goatscape.env, next to the subdomain folder
        dirname(__DIR__) . '/.env',                // ~/<subdomain>.dcism.org/.env (blocked by .htaccess)
    ];
    foreach ($candidates as $file) {
        if (is_file($file) && is_readable($file)) {
            return parse_env((string) file_get_contents($file));
        }
    }
    return null;
}

/** KEY=VALUE lines; # starts a comment line; values may be wrapped in "double" or 'single' quotes. */
function parse_env(string $text): array
{
    $env = [];
    foreach (preg_split('/\r\n|\n|\r/', $text) as $line) {
        $line = trim($line);
        if ($line === '' || $line[0] === '#' || strpos($line, '=') === false) {
            continue;
        }
        [$key, $value] = explode('=', $line, 2);
        $value = trim($value);
        $n = strlen($value);
        if ($n >= 2 && ($value[0] === '"' || $value[0] === "'") && $value[$n - 1] === $value[0]) {
            $value = substr($value, 1, -1);
        }
        $env[trim($key)] = $value;
    }
    return $env;
}

$env = load_env();
if ($env === null || empty($env['DB_NAME'])) {
    reply(503, ['error' => 'not configured']);
}
$IP_SALT = $env['IP_SALT'] ?? '';
$postgres = strtolower($env['DB_DRIVER'] ?? 'mysql') === 'pgsql';
if ($postgres) {
    $dsn = sprintf('pgsql:host=%s;port=%s;dbname=%s',
        $env['DB_HOST'] ?? 'localhost', $env['DB_PORT'] ?? '5432', $env['DB_NAME']);
} else {
    $dsn = sprintf('mysql:host=%s;port=%s;dbname=%s;charset=utf8mb4',
        $env['DB_HOST'] ?? 'localhost', $env['DB_PORT'] ?? '3306', $env['DB_NAME']);
}

try {
    $db = new PDO($dsn, $env['DB_USER'] ?? '', $env['DB_PASS'] ?? '', [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);
} catch (PDOException $e) {
    error_log('Goatscape scores API: cannot connect: ' . $e->getMessage());
    reply(503, ['error' => 'database unavailable']);
}

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';

if ($method === 'GET') {
    $limit = (int) ($_GET['limit'] ?? 10);
    $limit = max(1, min(50, $limit));
    $stmt = $db->prepare('SELECT initials, score, altitude, skin FROM scores
                          ORDER BY score DESC, created_at ASC, id ASC LIMIT :n');
    $stmt->bindValue(':n', $limit, PDO::PARAM_INT);
    $stmt->execute();
    $rows = [];
    foreach ($stmt->fetchAll() as $r) {
        $rows[] = [
            'initials' => $r['initials'],
            'score' => (int) $r['score'],
            'altitude' => (int) $r['altitude'],
            'skin' => $r['skin'],
        ];
    }
    reply(200, $rows);
}

if ($method !== 'POST') {
    header('Allow: GET, POST');
    reply(405, ['error' => 'method not allowed']);
}

// ---- add a score -----------------------------------------------------------

$raw = file_get_contents('php://input', false, null, 0, 2048);
$in = json_decode((string) $raw, true);
if (!is_array($in)) {
    reply(400, ['error' => 'expected a JSON object']);
}

$initials = $in['initials'] ?? null;
$score = $in['score'] ?? null;
$altitude = $in['altitude'] ?? null;
$skin = $in['skin'] ?? 'CLASSIC';

if (!is_string($initials) || !preg_match('/^[A-Z]{3}$/', $initials)) {
    reply(400, ['error' => 'initials must be three capital letters']);
}
if (!is_int($score) || $score < 1 || $score > 1000000) {
    reply(400, ['error' => 'bad score']);
}
if (!is_int($altitude) || $altitude < 0 || $altitude > 100000 || $score < $altitude * 10) {
    reply(400, ['error' => 'bad altitude']);
}
if (!is_string($skin) || !in_array($skin, SKINS, true)) {
    reply(400, ['error' => 'unknown skin']);
}

$ipHash = hash('sha256', $IP_SALT . '|' . ($_SERVER['REMOTE_ADDR'] ?? ''));

$since = $postgres
    ? "now() - INTERVAL '" . WINDOW_MINUTES . " minutes'"
    : 'NOW() - INTERVAL ' . WINDOW_MINUTES . ' MINUTE';
$stmt = $db->prepare('SELECT COUNT(*) FROM scores WHERE ip_hash = :ip AND created_at > ' . $since);
$stmt->execute([':ip' => $ipHash]);
if ((int) $stmt->fetchColumn() >= MAX_POSTS) {
    reply(429, ['error' => 'too many scores, try again later']);
}

$stmt = $db->prepare('INSERT INTO scores (initials, score, altitude, skin, ip_hash)
                      VALUES (:i, :s, :a, :k, :h)');
$stmt->execute([':i' => $initials, ':s' => $score, ':a' => $altitude, ':k' => $skin, ':h' => $ipHash]);

reply(201, ['ok' => true]);
