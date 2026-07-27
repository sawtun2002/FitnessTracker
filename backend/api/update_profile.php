<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$pdo = getDbConnection();
$authenticatedUserId = authenticate($pdo);
if (!$authenticatedUserId) {
    jsonResponse(['success' => false, 'message' => 'Unauthorized'], 401);
}

$body = getJsonBody();
$username = trim($body['username'] ?? '');
$weightKg = $body['weightKg'] ?? null;
$heightCm = $body['heightCm'] ?? null;
$currentPassword = $body['currentPassword'] ?? null;
$newPassword = $body['newPassword'] ?? null;
$showOnLeaderboard = !empty($body['showOnLeaderboard']) ? 1 : 0;

if (!$username || $weightKg === null || $heightCm === null) {
    jsonResponse(['success' => false, 'message' => 'Missing required fields'], 400);
}

if ($newPassword !== null) {
    // Changing password too - verify the current one server-side first, mirroring
    // register.php's principle: never trust the client's own check alone.
    $stmt = $pdo->prepare("SELECT password_hash FROM users WHERE id = :id");
    $stmt->execute(['id' => $authenticatedUserId]);
    $row = $stmt->fetch(PDO::FETCH_ASSOC);
    if (!$row || !password_verify((string) $currentPassword, $row['password_hash'])) {
        jsonResponse(['success' => false, 'message' => 'Current password is incorrect'], 401);
    }

    $stmt = $pdo->prepare(
        "UPDATE users SET username = :username, weight_kg = :weight_kg, height_cm = :height_cm,
         password_hash = :password_hash, show_on_leaderboard = :show_on_leaderboard
         WHERE id = :id"
    );
    $stmt->execute([
        'username' => $username,
        'weight_kg' => $weightKg,
        'height_cm' => $heightCm,
        'password_hash' => password_hash($newPassword, PASSWORD_BCRYPT),
        'show_on_leaderboard' => $showOnLeaderboard,
        'id' => $authenticatedUserId,
    ]);
} else {
    $stmt = $pdo->prepare(
        "UPDATE users SET username = :username, weight_kg = :weight_kg, height_cm = :height_cm,
         show_on_leaderboard = :show_on_leaderboard WHERE id = :id"
    );
    $stmt->execute([
        'username' => $username,
        'weight_kg' => $weightKg,
        'height_cm' => $heightCm,
        'show_on_leaderboard' => $showOnLeaderboard,
        'id' => $authenticatedUserId,
    ]);
}

jsonResponse(['success' => true, 'message' => 'Profile updated']);
