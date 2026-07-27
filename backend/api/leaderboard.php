<?php
require_once 'db_connect.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    jsonResponse(['success' => false, 'message' => 'Method not allowed'], 405);
}

$pdo = getDbConnection();
$authenticatedUserId = authenticate($pdo);
if (!$authenticatedUserId) {
    jsonResponse(['success' => false, 'message' => 'Unauthorized'], 401);
}

// How many days back to count workouts over - default a week, clamp to a sane range.
$days = isset($_GET['days']) ? (int)$_GET['days'] : 7;
if ($days < 1) $days = 1;
if ($days > 90) $days = 90;
$sinceMillis = round(microtime(true) * 1000) - ($days * 24 * 60 * 60 * 1000);

$stmt = $pdo->prepare(
    "SELECT u.username, COUNT(*) AS workout_count
     FROM workouts w
     JOIN users u ON u.id = w.user_id
     WHERE w.date_millis >= :since_millis AND u.show_on_leaderboard = 1
     GROUP BY w.user_id, u.username
     ORDER BY workout_count DESC
     LIMIT 20"
);
$stmt->execute(['since_millis' => $sinceMillis]);
$rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

$entries = array_map(function ($row) {
    return ['username' => $row['username'], 'workoutCount' => (int)$row['workout_count']];
}, $rows);

// The caller's own count/rank, even if they're outside the top 20.
$ownStmt = $pdo->prepare(
    "SELECT COUNT(*) AS workout_count FROM workouts WHERE user_id = :user_id AND date_millis >= :since_millis"
);
$ownStmt->execute(['user_id' => $authenticatedUserId, 'since_millis' => $sinceMillis]);
$ownCount = (int)($ownStmt->fetch(PDO::FETCH_ASSOC)['workout_count'] ?? 0);

$rankStmt = $pdo->prepare(
    "SELECT COUNT(*) AS higher_count FROM (
         SELECT w.user_id, COUNT(*) AS workout_count
         FROM workouts w
         JOIN users u ON u.id = w.user_id
         WHERE w.date_millis >= :since_millis AND u.show_on_leaderboard = 1
         GROUP BY w.user_id
         HAVING workout_count > :own_count
     ) AS ranked_above"
);
$rankStmt->execute(['since_millis' => $sinceMillis, 'own_count' => $ownCount]);
$higherCount = (int)($rankStmt->fetch(PDO::FETCH_ASSOC)['higher_count'] ?? 0);

$ownUsernameStmt = $pdo->prepare("SELECT username FROM users WHERE id = :id LIMIT 1");
$ownUsernameStmt->execute(['id' => $authenticatedUserId]);
$ownUsername = $ownUsernameStmt->fetch(PDO::FETCH_ASSOC)['username'] ?? '';

$you = ['username' => $ownUsername, 'workoutCount' => $ownCount, 'rank' => $higherCount + 1];

jsonResponse(['success' => true, 'entries' => $entries, 'you' => $you]);
