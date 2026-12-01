CREATE TABLE users (
    id             uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    email          varchar(254) UNIQUE,
    phone          varchar(16)  UNIQUE,
    password_hash  varchar(100),
    full_name      varchar(100) NOT NULL,
    role           varchar(20)  NOT NULL DEFAULT 'USER',
    enabled        boolean      NOT NULL DEFAULT true,
    email_verified boolean      NOT NULL DEFAULT false,
    created_at     timestamptz  NOT NULL DEFAULT now()
);