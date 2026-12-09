CREATE TABLE variante (
    id          BIGSERIAL   PRIMARY KEY,
    producto_id BIGINT      NOT NULL REFERENCES producto (id),
    talle       VARCHAR(3)  NOT NULL CHECK (talle IN ('S', 'M', 'L', 'XL', 'XXL')),
    color       VARCHAR(30) NOT NULL,
    -- Última protección: la aplicación valida antes para dar un mensaje claro.
    stock       INTEGER     NOT NULL CHECK (stock >= 0)
);

-- Una prenda no puede tener dos variantes con el mismo talle y color ("Negro" y "negro" son el mismo color).
CREATE UNIQUE INDEX variante_talle_color_unico ON variante (producto_id, talle, lower(color));

CREATE TABLE movimiento_stock (
    id               BIGSERIAL    PRIMARY KEY,
    -- Sin ON DELETE: una variante con movimientos no se puede eliminar.
    variante_id      BIGINT       NOT NULL REFERENCES variante (id),
    tipo             VARCHAR(15)  NOT NULL
                                  CHECK (tipo IN ('CARGA_INICIAL', 'INGRESO', 'AJUSTE', 'VENTA', 'DEVOLUCION')),
    cambio           INTEGER      NOT NULL,
    stock_resultante INTEGER      NOT NULL CHECK (stock_resultante >= 0),
    motivo           VARCHAR(200),
    creado_en        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX movimiento_stock_variante ON movimiento_stock (variante_id, creado_en);
