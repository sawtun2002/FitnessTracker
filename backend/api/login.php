<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$body = getJsonBody();
$email = trim($body['email'] ?? '');
$password = $body['password'] ?? '';

if (!$email || !$password) {
    jsonResponse(['success' => false, 'message' => 'Missing email or password'], 400);
}

$pdo = getDbConnection();
$stmt = $pdo->prepare("SELECT * FROM users WHERE email = :email LIMIT 1");
$stmt->execute(['email' => $email]);
$user = $stmt->fetch(PDO::FETCH_ASSOC);

if (!$user || !password_verify($password, $user['password_hash'])) {
    jsonResponse(['success' => false, 'message' => 'Invalid email or password'], 401);
}

$newToken = bin2hex(random_bytes(32));
$update = $pdo->prepare("UPDATE users SET auth_token = :token, token_expires_at = :expires_at WHERE id = :id");
$update->execute(['token' => $newToken, 'expires_at' => tokenExpiryMillis(), 'id' => $user['id']]);

jsonResponse([
    'success' => true,
    'message' => 'Login successful',
    'userId' => $user['id'],
    'token' => $newToken,
    'weightKg' => (float) $user['weight_kg'],
    'heightCm' => (float) $user['height_cm']
]);
