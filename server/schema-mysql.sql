-- Goatscape online high scores (MySQL / MariaDB).
-- Run once in the DCISM database (phpMyAdmin > SQL, or the mysql command line).

CREATE TABLE IF NOT EXISTS scores (
  id         INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  initials   CHAR(3)      NOT NULL,
  score      INT UNSIGNED NOT NULL,
  altitude   INT UNSIGNED NOT NULL,
  skin       VARCHAR(20)  NOT NULL DEFAULT 'CLASSIC',
  ip_hash    CHAR(64)     NOT NULL,             -- salted hash, only for rate limiting
  created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_score (score),
  KEY idx_ip_time (ip_hash, created_at),
  CONSTRAINT chk_score CHECK (score BETWEEN 1 AND 1000000),
  CONSTRAINT chk_altitude CHECK (altitude <= 100000),
  -- every score includes 10 points per metre climbed, so a lower score is impossible
  CONSTRAINT chk_climb CHECK (score >= altitude * 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
