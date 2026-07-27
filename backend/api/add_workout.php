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
$required = ['id', 'userId', 'type', 'dateMillis', 'durationMinutes'];
foreach ($required as $field) {
    if (!isset($body[$field])) {
        jsonResponse(['success' => false, 'message' => "Missing field: $field"], 400);
    }
}

if ($body['userId'] !== $authenticatedUserId) {
    jsonResponse(['success' => false, 'message' => 'Forbidden'], 403);
}

// INSERT ... ON DUPLICATE KEY UPDATE - lets the same call work for both a first
// sync and any later edit of an already-synced workout.
$stmt = $pdo->prepare(
    "INSERT INTO workouts
        (id, user_id, type, date_millis, duration_minutes, notes,
         distance_km, route_json, elevation_gain_meters, avg_cadence_rpm, sets_json)
     VALUES
        (:id, :user_id, :type, :date_millis, :duration_minutes, :notes,
         :distance_km, :route_json, :elevation_gain_meters, :avg_cadence_rpm, :sets_json)
     ON DUPLICATE KEY UPDATE
        duration_minutes = VALUES(duration_minutes),
        notes = VALUES(notes),
        distance_km = VALUES(distance_km),
        route_json = VALUES(route_json),
        elevation_gain_meters = VALUES(elevation_gain_meters),
        avg_cadence_rpm = VALUES(avg_cadence_rpm),
        sets_json = VALUES(sets_json)"
);

$stmt->execute([
    'id' => $body['id'],
    'user_id' => $body['userId'],
    'type' => $body['type'],
    'date_millis' => $body['dateMillis'],
    'duration_minutes' => $body['durationMinutes'],
    'notes' => $body['notes'] ?? '',
    'distance_km' => $body['distanceKm'] ?? null,
    'route_json' => $body['routeJson'] ?? null,
    'elevation_gain_meters' => $body['elevationGainMeters'] ?? null,
    'avg_cadence_rpm' => $body['avgCadenceRpm'] ?? null,
    'sets_json' => $body['setsJson'] ?? null,
]);

jsonResponse(['success' => true, 'message' => 'Workout synced']);
