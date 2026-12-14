CREATE TABLE venta (
    id                 BIGSERIAL    PRIMARY KEY,
    comprador_nombre   VARCHAR(120) NOT NULL,
    -- Normalizado: +549 y 10 dígitos.
    comprador_telefono VARCHAR(20)  NOT NULL,
    canal              VARCHAR(12)  NOT NULL CHECK (canal IN ('WHATSAPP', 'INSTAGRAM', 'PRESENCIAL', 'OTRO')),
    estado             VARCHAR(10)  NOT NULL CHECK (estado IN ('CONFIRMADA', 'ANULADA')),
    creada_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    anulada_en         TIMESTAMPTZ
);

CREATE INDEX venta_creada_en ON venta (creada_en);

-- Cada ítem copia los datos de la prenda al venderla: no cambian si después se modifica el catálogo.
CREATE TABLE item_venta (
    id              BIGSERIAL     PRIMARY KEY,
    venta_id        BIGINT        NOT NULL REFERENCES venta (id),
    -- Sin ON DELETE: una variante vendida tiene movimientos y no se puede eliminar.
    variante_id     BIGINT        NOT NULL REFERENCES variante (id),
    nombre_prenda   VARCHAR(120)  NOT NULL,
    talle           VARCHAR(3)    NOT NULL,
    color           VARCHAR(30)   NOT NULL,
    cantidad        INTEGER       NOT NULL CHECK (cantidad > 0),
    precio_unitario NUMERIC(12,2) NOT NULL,
    subtotal        NUMERIC(12,2) NOT NULL,
    -- Última protección: la aplicación rechaza antes las variantes repetidas con un mensaje claro.
    UNIQUE (venta_id, variante_id)
);
