CREATE TABLE token_recuperacion (
    id               BIGSERIAL   PRIMARY KEY,
    administrador_id BIGINT      NOT NULL REFERENCES administrador (id) ON DELETE CASCADE,
    -- SHA-256 del token en hexadecimal: el token en sí nunca se guarda.
    hash_token       CHAR(64)    NOT NULL UNIQUE,
    vence_en         TIMESTAMPTZ NOT NULL,
    usado_en         TIMESTAMPTZ,
    creado_en        TIMESTAMPTZ NOT NULL DEFAULT now()
);
