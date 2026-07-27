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

$userId = $_GET['userId'] ?? null;
if (!$userId || $userId !== $authenticatedUserId) {
    jsonResponse(['success' => false, 'message' => 'Forbidden'], 403);
}

$stmt = $pdo->prepare("SELECT * FROM workouts WHERE user_id = :user_id ORDER BY date_millis DESC");
$stmt->execute(['user_id' => $userId]);
$rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

$workouts = array_map(function ($row) {
    return [
        'id' => $row['id'],
        'userId' => $row['user_id'],
        'type' => $row['type'],
        'dateMillis' => (int)$row['date_millis'],
        'durationMinutes' => (int)$row['duration_minutes'],
        'notes' => $row['notes'] ?? '',
        'distanceKm' => $row['distance_km'] !== null ? (float)$row['distance_km'] : null,
        'routeJson' => $row['route_json'],
        'elevationGainMeters' => $row['elevation_gain_meters'] !== null ? (float)$row['elevation_gain_meters'] : null,
        'avgCadenceRpm' => $row['avg_cadence_rpm'] !== null ? (int)$row['avg_cadence_rpm'] : null,
        'setsJson' => $row['sets_json'],
    ];
}, $rows);

jsonResponse(['success' => true, 'workouts' => $workouts]);
