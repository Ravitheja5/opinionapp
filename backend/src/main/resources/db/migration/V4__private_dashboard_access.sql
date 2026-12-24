CREATE TABLE private_dashboard_access (
  id UUID PRIMARY KEY,
  mirror_id UUID NOT NULL UNIQUE REFERENCES mirrors(id) ON DELETE CASCADE,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_private_dashboard_access_mirror ON private_dashboard_access(mirror_id);
