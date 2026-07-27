<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$body = getJsonBody();
$email = trim($body['email'] ?? '');
$code = trim($body['code'] ?? '');
$newPassword = $body['newPassword'] ?? '';

if (!$email || !$code || !$newPassword) {
    jsonResponse(['success' => false, 'message' => 'Missing required fields'], 400);
}

$pdo = getDbConnection();
$stmt = $pdo->prepare("SELECT id, reset_code, reset_code_expires_at FROM users WHERE email = :email LIMIT 1");
$stmt->execute(['email' => $email]);
$user = $stmt->fetch(PDO::FETCH_ASSOC);

$isValid = $user
    && $user['reset_code'] !== null
    && hash_equals($user['reset_code'], $code)
    && $user['reset_code_expires_at'] > round(microtime(true) * 1000);

if (!$isValid) {
    jsonResponse(['success' => false, 'message' => 'Invalid or expired code'], 401);
}

// Single-use: clear the code so it can't be replayed. Also invalidate the existing
// auth token - changing the password should end any session relying on the old one.
$update = $pdo->prepare(
    "UPDATE users
     SET password_hash = :password_hash, reset_code = NULL, reset_code_expires_at = NULL,
         auth_token = NULL, token_expires_at = NULL
     WHERE id = :id"
);
$update->execute([
    'password_hash' => password_hash($newPassword, PASSWORD_BCRYPT),
    'id' => $user['id'],
]);

jsonResponse(['success' => true, 'message' => 'Password reset successfully']);
