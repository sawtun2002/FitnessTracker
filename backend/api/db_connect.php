<?php
// Shared database connection + small helpers used across every endpoint.
// Update these four constants to match your local MySQL setup (XAMPP/MAMP default
// values shown below).

define('DB_HOST', 'localhost');
define('DB_PORT', '3307'); // XAMPP's bundled MySQL runs on 3307 here to avoid conflicting with another MySQL service already on 3306
define('DB_NAME', 'fitness_tracker_db');
define('DB_USER', 'root');
define('DB_PASS', '');

function getDbConnection(): PDO {
    try {
        $pdo = new PDO(
            "mysql:host=" . DB_HOST . ";port=" . DB_PORT . ";dbname=" . DB_NAME . ";charset=utf8mb4",
            DB_USER,
            DB_PASS
        );
        $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
        return $pdo;
    } catch (PDOException $e) {
        http_response_code(500);
        echo json_encode(['success' => false, 'message' => 'Database connection failed']);
        exit;
    }
}

function jsonResponse(array $data, int $statusCode = 200): void {
    http_response_code($statusCode);
    header('Content-Type: application/json');
    echo json_encode($data);
    exit;
}

function getJsonBody(): array {
    $raw = file_get_contents('php://input');
    $data = json_decode($raw, true);
    return is_array($data) ? $data : [];
}

/** Very simple bearer-token check against the users table. Returns user_id or null. */
function authenticate(PDO $pdo): ?string {
    $headers = getallheaders();
    $authHeader = $headers['Authorization'] ?? '';
    if (empty($authHeader)) return null;

    $stmt = $pdo->prepare("SELECT id, token_expires_at FROM users WHERE auth_token = :token LIMIT 1");
    $stmt->execute(['token' => $authHeader]);
    $row = $stmt->fetch(PDO::FETCH_ASSOC);
    if (!$row) return null;

    // Expired tokens are treated as unauthenticated - the client's own interceptor
    // reacts to the resulting 401 by clearing its stored token (see RetrofitClient.kt).
    if ($row['token_expires_at'] !== null && $row['token_expires_at'] < round(microtime(true) * 1000)) {
        return null;
    }
    return $row['id'];
}

/** 30 days, in milliseconds - matches the epoch-millis convention used elsewhere (date_millis etc). */
function tokenExpiryMillis(): int {
    return round(microtime(true) * 1000) + (30 * 24 * 60 * 60 * 1000);
}

/** 15 minutes - short-lived on purpose, this is a password-reset code, not a session token. */
function resetCodeExpiryMillis(): int {
    return round(microtime(true) * 1000) + (15 * 60 * 1000);
}
