-- PostgreSQL Database Schema for StreamFlow

-- Drop tables if they exist to start clean
DROP TABLE IF EXISTS processing_logs CASCADE;
DROP TABLE IF EXISTS queue CASCADE;
DROP TABLE IF EXISTS videos CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS process_types CASCADE;

-- Create Users table
CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    email VARCHAR(120) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create Videos table
CREATE TABLE videos (
    video_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    video_name VARCHAR(200) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    category VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    progress INT NOT NULL DEFAULT 0,
    upload_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolution VARCHAR(20) DEFAULT NULL,
    fps INT DEFAULT NULL
);

-- Create Queue table
CREATE TABLE queue (
    queue_id SERIAL PRIMARY KEY,
    video_id INT NOT NULL UNIQUE REFERENCES videos(video_id) ON DELETE CASCADE,
    position INT NOT NULL
);

-- Create Processing Logs table
CREATE TABLE processing_logs (
    log_id SERIAL PRIMARY KEY,
    video_id INT REFERENCES videos(video_id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    details VARCHAR(255),
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create Process Types table
CREATE TABLE process_types (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

-- Seed Initial Default Admin User
-- Password is BCrypt hash for 'Admin@123'
INSERT INTO users (username, password, role, email, active) 
VALUES ('admin', '$2a$10$ch.asW6OSdnyee85aUYyt.J1BV/3U0iIwOJElevWi255CRMlt413C', 'ADMIN', 'admin@videoqueue.local', TRUE);
