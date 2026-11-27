-- IT Cafe Forum: database for a fresh install.
-- Run once:  mariadb -u root < schema.sql
-- Skip this file if you have a dump of your old database; import the dump instead.

CREATE DATABASE IF NOT EXISTS projectdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE projectdb;

CREATE TABLE IF NOT EXISTS users (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    uname     VARCHAR(50)  NOT NULL UNIQUE,
    upasshash VARCHAR(255) NOT NULL,
    recovery_hash VARCHAR(255) NULL   -- hash of the recovery code for "forgot password"
);

-- exactly 3 columns: TopicService inserts with VALUES (null, ?, ?)
CREATE TABLE IF NOT EXISTS topics (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(200) NOT NULL UNIQUE,
    description TEXT NULL
);

CREATE TABLE IF NOT EXISTS messages (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    topic_id  INT NOT NULL,
    user_id   INT NOT NULL,
    msg       TEXT NOT NULL,
    date_sent DATETIME NOT NULL,
    FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)  REFERENCES users(id)
);

-- Test user: login "test", password "test123".
-- Stored in the old SHA-256 format; the first login upgrades it automatically.
INSERT IGNORE INTO users (uname, upasshash) VALUES ('test', SHA2('test123', 256));
