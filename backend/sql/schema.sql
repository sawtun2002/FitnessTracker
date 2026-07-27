-- Fitness Tracker MySQL schema
-- Import this into your MySQL server (e.g. via phpMyAdmin in XAMPP) before
-- using the PHP API scripts in ../api.

CREATE DATABASE IF NOT EXISTS fitness_tracker_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE fitness_tracker_db;

CREATE TABLE users (
    id CHAR(36) PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    weight_kg DECIMAL(5,2) NOT NULL,
    height_cm DECIMAL(5,2) NOT NULL,
    auth_token VARCHAR(64) NULL,
    token_expires_at BIGINT NULL,
    reset_code VARCHAR(6) NULL,
    reset_code_expires_at BIGINT NULL,
    date_joined BIGINT NOT NULL,
    show_on_leaderboard TINYINT(1) NOT NULL DEFAULT 1,
    INDEX idx_email (email)
) ENGINE=InnoDB;

CREATE TABLE workouts (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    type ENUM('RUNNING', 'CYCLING', 'WEIGHTLIFTING', 'SWIMMING', 'YOGA', 'WALKING') NOT NULL,
    date_millis BIGINT NOT NULL,
    duration_minutes INT NOT NULL,
    notes TEXT,

    -- Cardio-specific (nullable - only used by Running/Cycling)
    distance_km DECIMAL(8,3) NULL,
    route_json LONGTEXT NULL,
    elevation_gain_meters DECIMAL(8,2) NULL,
    avg_cadence_rpm INT NULL,

    -- Weightlifting-specific (nullable - only used by Weightlifting)
    sets_json LONGTEXT NULL,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_date (user_id, date_millis)
) ENGINE=InnoDB;

CREATE TABLE goals (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    activity_type ENUM('RUNNING', 'CYCLING', 'WEIGHTLIFTING', 'SWIMMING', 'YOGA', 'WALKING') NULL,
    goal_type ENUM('DISTANCE_KM', 'DURATION_MINUTES', 'CALORIES', 'WORKOUT_COUNT') NOT NULL,
    target_value DECIMAL(10,2) NOT NULL,
    current_value DECIMAL(10,2) NOT NULL DEFAULT 0,
    deadline BIGINT NOT NULL,

    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
