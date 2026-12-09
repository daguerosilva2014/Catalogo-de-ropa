CREATE TABLE categoria (
    id     BIGSERIAL   PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL
);

-- "Remeras" y "remeras" son la misma categoría. La aplicación lo valida antes para dar un mensaje claro;
-- el índice protege además ante dos altas simultáneas.
CREATE UNIQUE INDEX categoria_nombre_unico ON categoria (lower(nombre));
