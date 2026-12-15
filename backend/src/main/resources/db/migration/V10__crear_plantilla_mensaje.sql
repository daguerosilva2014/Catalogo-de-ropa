-- Solo guarda los mensajes que el administrador modificó: el texto original está en el código (TipoMensaje).
-- Restaurar el original es borrar la fila.
CREATE TABLE plantilla_mensaje (
    tipo           VARCHAR(30)   PRIMARY KEY CHECK (tipo IN ('CONSULTA_COMPRA')),
    texto          VARCHAR(1000) NOT NULL,
    actualizada_en TIMESTAMPTZ   NOT NULL
);
