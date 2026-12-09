CREATE TABLE administrador (
    id                   BIGSERIAL    PRIMARY KEY,
    correo               VARCHAR(254) NOT NULL UNIQUE,
    hash_contrasena      VARCHAR(100) NOT NULL,
    version_credenciales INTEGER      NOT NULL DEFAULT 0,
    creado_en            TIMESTAMPTZ  NOT NULL DEFAULT now()
);
