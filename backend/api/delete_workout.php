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

$id = $_GET['id'] ?? null;
if (!$id) {
    jsonResponse(['success' => false, 'message' => 'Missing workout id'], 400);
}

// Only delete if the workout actually belongs to the authenticated user.
$stmt = $pdo->prepare("DELETE FROM workouts WHERE id = :id AND user_id = :user_id");
$stmt->execute(['id' => $id, 'user_id' => $authenticatedUserId]);

jsonResponse(['success' => true, 'message' => 'Workout deleted']);
