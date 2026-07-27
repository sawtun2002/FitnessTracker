<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$body = getJsonBody();
$email = trim($body['email'] ?? '');
if (!$email) {
    jsonResponse(['success' => false, 'message' => 'Missing email'], 400);
}

$pdo = getDbConnection();
$stmt = $pdo->prepare("SELECT id FROM users WHERE email = :email LIMIT 1");
$stmt->execute(['email' => $email]);
$user = $stmt->fetch(PDO::FETCH_ASSOC);

// Only generate/send a code if the account exists, but respond identically either
// way - a different response for "unknown email" vs "sent" would let an attacker
// enumerate registered emails.
if ($user) {
    $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
    $update = $pdo->prepare("UPDATE users SET reset_code = :code, reset_code_expires_at = :expires WHERE id = :id");
    $update->execute(['code' => $code, 'expires' => resetCodeExpiryMillis(), 'id' => $user['id']]);

    // Best-effort: a misconfigured local mail server shouldn't block the response,
    // and shouldn't reveal anything different to the caller either way.
    @mail(
        $email,
        'Fitness Tracker password reset code',
        "Your password reset code is: $code\n\nThis code expires in 15 minutes. If you didn't request this, you can ignore this email."
    );
}

jsonResponse(['success' => true, 'message' => 'If that email is registered, a reset code has been sent.']);
