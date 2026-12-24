CREATE TABLE creators (id UUID PRIMARY KEY, email VARCHAR(254), display_name VARCHAR(60) NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE mirrors (id UUID PRIMARY KEY, creator_id UUID REFERENCES creators(id), slug VARCHAR(100) UNIQUE NOT NULL, display_name VARCHAR(60) NOT NULL, claim_token_hash VARCHAR(64) NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE questions (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE NOT NULL, prompt TEXT NOT NULL, type VARCHAR(20) NOT NULL, sort_order INT NOT NULL);
CREATE TABLE question_options (id UUID PRIMARY KEY, question_id UUID NOT NULL REFERENCES questions(id) ON DELETE CASCADE, label VARCHAR(100) NOT NULL, sort_order INT NOT NULL);
CREATE TABLE responses (id UUID PRIMARY KEY, mirror_id UUID NOT NULL REFERENCES mirrors(id), respondent_name VARCHAR(60), fingerprint_hash VARCHAR(64), submitted_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(mirror_id, fingerprint_hash));
CREATE TABLE response_answers (id UUID PRIMARY KEY, response_id UUID NOT NULL REFERENCES responses(id) ON DELETE CASCADE, question_id UUID NOT NULL REFERENCES questions(id), option_id UUID REFERENCES question_options(id), answer_text TEXT);
CREATE TABLE payments (id UUID PRIMARY KEY, mirror_id UUID NOT NULL REFERENCES mirrors(id), razorpay_order_id VARCHAR(100) UNIQUE, razorpay_payment_id VARCHAR(100) UNIQUE, amount_minor INT NOT NULL DEFAULT 9900, currency CHAR(3) NOT NULL DEFAULT 'INR', state VARCHAR(20) NOT NULL DEFAULT 'CREATED', refund_state VARCHAR(20), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE payment_webhook_events (id UUID PRIMARY KEY, provider_event_id VARCHAR(150) UNIQUE, event_type VARCHAR(100) NOT NULL, payload TEXT, processed BOOLEAN NOT NULL DEFAULT FALSE, received_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE unlocks (id UUID PRIMARY KEY, mirror_id UUID NOT NULL REFERENCES mirrors(id), payment_id UUID REFERENCES payments(id), granted_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(mirror_id));
CREATE TABLE campaign_settings (id UUID PRIMARY KEY, timezone VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata', starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL, state VARCHAR(20) NOT NULL);
CREATE TABLE creator_auth_tokens (id UUID PRIMARY KEY, creator_id UUID NOT NULL REFERENCES creators(id), token_hash VARCHAR(64) NOT NULL, expires_at TIMESTAMPTZ NOT NULL, consumed_at TIMESTAMPTZ);
CREATE TABLE abuse_reports (id UUID PRIMARY KEY, mirror_id UUID REFERENCES mirrors(id), reason TEXT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'OPEN', created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE moderation_events (id UUID PRIMARY KEY, abuse_report_id UUID REFERENCES abuse_reports(id), action VARCHAR(50) NOT NULL, actor VARCHAR(100), note TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE INDEX idx_mirrors_creator ON mirrors(creator_id);
CREATE INDEX idx_responses_mirror ON responses(mirror_id);
CREATE INDEX idx_payments_mirror ON payments(mirror_id);
INSERT INTO questions(id,code,prompt,type,sort_order) VALUES
(gen_random_uuid(),'overall','What is one thing they do that makes people feel good?','TEXT',1),
(gen_random_uuid(),'2027','What should they carry into 2027?','TEXT',2);
INSERT INTO campaign_settings(id,timezone,starts_at,ends_at,state) VALUES(gen_random_uuid(),'Asia/Kolkata','2026-12-30T18:30:00Z','2027-01-02T18:30:00Z','LIVE');
