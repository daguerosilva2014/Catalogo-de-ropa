CREATE TABLE producto (
    id             BIGSERIAL     PRIMARY KEY,
    nombre         VARCHAR(120)  NOT NULL,
    descripcion    VARCHAR(2000),
    -- Sin ON DELETE: la base impide eliminar una categoría que todavía tiene prendas.
    categoria_id   BIGINT        REFERENCES categoria (id),
    -- Un único precio para todas las variantes de la prenda. Puede faltar mientras es un borrador.
    precio         NUMERIC(12, 2) CHECK (precio > 0),
    estado         VARCHAR(12)   NOT NULL DEFAULT 'BORRADOR'
                                 CHECK (estado IN ('BORRADOR', 'PUBLICADO', 'DESPUBLICADO')),
    creado_en      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX producto_categoria ON producto (categoria_id);
