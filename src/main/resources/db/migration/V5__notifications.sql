--(Salda i obavijesti) - migracija V5
--
-- In-app obavijesti: kanal IN_APP obrasca Abstract Factory sprema poruke ovdje, a frontend ih
-- čita preko GET /api/notifications. Stupac se zove is_read jer je "read" rezervirana riječ
-- u dijelu SQL dijalekata. ON DELETE CASCADE na users(id) iz istog razloga kao u V4.

CREATE TABLE notifications (
    id         uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message    varchar(500) NOT NULL,
    is_read    boolean      NOT NULL DEFAULT false,
    created_at timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user ON notifications(user_id, created_at DESC);
