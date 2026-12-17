-- Goatscape online high scores (PostgreSQL).
-- Run once in the DCISM database (pgAdmin > Query Tool, or psql).

CREATE TABLE IF NOT EXISTS scores (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  initials   CHAR(3)     NOT NULL CHECK (initials ~ '^[A-Z]{3}$'),
  score      INTEGER     NOT NULL CHECK (score BETWEEN 1 AND 1000000),
  altitude   INTEGER     NOT NULL CHECK (altitude BETWEEN 0 AND 100000),
  skin       VARCHAR(20) NOT NULL DEFAULT 'CLASSIC',
  ip_hash    CHAR(64)    NOT NULL,             -- salted hash, only for rate limiting
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  -- every score includes 10 points per metre climbed, so a lower score is impossible
  CHECK (score >= altitude * 10)
);

CREATE INDEX IF NOT EXISTS idx_scores_score ON scores (score DESC);
CREATE INDEX IF NOT EXISTS idx_scores_ip_time ON scores (ip_hash, created_at);
