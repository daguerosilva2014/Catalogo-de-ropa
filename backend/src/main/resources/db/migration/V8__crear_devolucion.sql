CREATE TABLE devolucion (
    id        BIGSERIAL    PRIMARY KEY,
    venta_id  BIGINT       NOT NULL REFERENCES venta (id),
    -- 150 y no 200: se copia al motivo del movimiento de stock (200) precedido por el número de venta.
    motivo    VARCHAR(150),
    creada_en TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX devolucion_venta ON devolucion (venta_id);

CREATE TABLE item_devolucion (
    id            BIGSERIAL PRIMARY KEY,
    devolucion_id BIGINT    NOT NULL REFERENCES devolucion (id),
    item_venta_id BIGINT    NOT NULL REFERENCES item_venta (id),
    cantidad      INTEGER   NOT NULL CHECK (cantidad > 0),
    UNIQUE (devolucion_id, item_venta_id)
);
