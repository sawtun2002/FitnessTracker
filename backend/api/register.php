<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$body = getJsonBody();
$username = trim($body['username'] ?? '');
$email = trim($body['email'] ?? '');
$password = $body['password'] ?? '';
$weightKg = $body['weightKg'] ?? null;
$heightCm = $body['heightCm'] ?? null;

if (!$username || !$email || !$password || $weightKg === null || $heightCm === null) {
    jsonResponse(['success' => false, 'message' => 'Missing required fields'], 400);
}

$pdo = getDbConnection();

$check = $pdo->prepare("SELECT id FROM users WHERE email = :email");
$check->execute(['email' => $email]);
if ($check->fetch()) {
    jsonResponse(['success' => false, 'message' => 'Email already registered'], 409);
}

$id = bin2hex(random_bytes(16));
// Server-side hash: even though the Android client already salts+hashes locally,
// the server independently hashes whatever it receives - never trust the client
// to be the only line of defence.
$passwordHash = password_hash($password, PASSWORD_BCRYPT);
$token = bin2hex(random_bytes(32));

$stmt = $pdo->prepare(
    "INSERT INTO users (id, username, email, password_hash, weight_kg, height_cm, auth_token, token_expires_at, date_joined)
     VALUES (:id, :username, :email, :password_hash, :weight_kg, :height_cm, :auth_token, :token_expires_at, :date_joined)"
);
$stmt->execute([
    'id' => $id,
    'username' => $username,
    'email' => $email,
    'password_hash' => $passwordHash,
    'weight_kg' => $weightKg,
    'height_cm' => $heightCm,
    'auth_token' => $token,
    'token_expires_at' => tokenExpiryMillis(),
    'date_joined' => round(microtime(true) * 1000)
]);

jsonResponse(['success' => true, 'message' => 'Registered successfully', 'userId' => $id, 'token' => $token]);
