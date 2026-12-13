-- (Grupe i troškovi) - migracija V4
--
-- Grupa je skup korisnika koji dijele troškove. Tablica se zove expense_groups (a ne "groups")
-- da se izbjegne sudar s SQL ključnim riječima.
--
-- ON DELETE CASCADE na users(id): AbstractIntegrationTest čisti bazu s
-- "TRUNCATE TABLE users CASCADE", a to kaskadno briše i sve tablice koje (izravno ili
-- neizravno) referenciraju users. Zato SVAKA nova tablica mora lancem FK-ova voditi do users.

CREATE TABLE expense_groups (
    id         uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    name       varchar(100) NOT NULL,
    owner_id   uuid         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE group_members (
    group_id  uuid        NOT NULL REFERENCES expense_groups(id) ON DELETE CASCADE,
    user_id   uuid        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    joined_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (group_id, user_id)
);
CREATE INDEX idx_group_members_user ON group_members(user_id);
