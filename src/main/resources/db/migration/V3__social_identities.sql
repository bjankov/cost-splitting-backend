CREATE TABLE social_identities (
    id         uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider   varchar(20)  NOT NULL,
    subject    varchar(255) NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_social_provider_subject UNIQUE (provider, subject)
);
CREATE INDEX idx_social_identities_user ON social_identities(user_id);