-- (Grupe i troškovi) - migracija V6
--
-- expenses       : zaglavlje troška (tko je platio, način podjele, STATUS za obrazac State)
-- expense_items  : stavke računa; "category" je opcionalna i iz nje se gradi stablo
--                  Composite obrasca (račun -> kategorija -> stavka)
-- expense_shares : sudionici i njihovi udjeli. input_value je ono što je korisnik unio
--                  (težina ili iznos u centima), amount_cents se popunjava TEK pri potvrdi
--                  troška (kad SplitCalculator izračuna podjelu). "position" čuva redoslijed
--                  jer o njemu ovisi raspodjela preostalih centa (PositionalRemainderRounding).
--
-- Iznosi su u centima (bigint), nikad decimalni brojevi.

CREATE TABLE expenses (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id    uuid         NOT NULL REFERENCES expense_groups(id) ON DELETE CASCADE,
    payer_id    uuid         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    description varchar(200) NOT NULL,
    split_mode  varchar(20)  NOT NULL,
    status      varchar(20)  NOT NULL DEFAULT 'DRAFT',
    created_at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX idx_expenses_group ON expenses(group_id);

CREATE TABLE expense_items (
    id           uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    expense_id   uuid         NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    position     int          NOT NULL,
    category     varchar(60),
    name         varchar(100) NOT NULL,
    amount_cents bigint       NOT NULL CHECK (amount_cents > 0)
);
CREATE INDEX idx_expense_items_expense ON expense_items(expense_id);

CREATE TABLE expense_shares (
    expense_id   uuid   NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    user_id      uuid   NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    position     int    NOT NULL,
    input_value  bigint NOT NULL DEFAULT 0,
    amount_cents bigint,
    PRIMARY KEY (expense_id, user_id)
);
