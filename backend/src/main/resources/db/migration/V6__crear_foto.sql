-- Las fotos pertenecen a la prenda y a un color, no a una variante: se comparten entre los talles de ese color
-- y se pueden cargar antes de crear las variantes.
CREATE TABLE foto (
    id             BIGSERIAL    PRIMARY KEY,
    producto_id    BIGINT       NOT NULL REFERENCES producto (id),
    color          VARCHAR(30)  NOT NULL,
    -- Nombre del archivo en el almacenamiento (UUID y extensión); nunca el nombre que envía el usuario.
    clave          VARCHAR(100) NOT NULL UNIQUE,
    tipo_contenido VARCHAR(20)  NOT NULL,
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX foto_producto ON foto (producto_id);
