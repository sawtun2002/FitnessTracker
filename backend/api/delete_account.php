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

// workouts.user_id and goals.user_id both have ON DELETE CASCADE (see sql/schema.sql),
// so removing the user row alone cleans up every dependent row too.
$stmt = $pdo->prepare("DELETE FROM users WHERE id = :id");
$stmt->execute(['id' => $authenticatedUserId]);

jsonResponse(['success' => true, 'message' => 'Account deleted']);
