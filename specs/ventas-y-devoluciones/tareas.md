# Tareas: ventas y devoluciones

Cada tarea deja el proyecto compilando y con sus pruebas pasando, e incluye su pantalla para poder probarla.

- [x] 1. Mover `Telefono` y `TelefonoArgentino` (y su prueba) de `catalogo` a `comun`.
- [x] 2. Confirmar ventas: `V7`, entidades, operaciones nuevas de `OperacionesDeStock`, `POST /ventas` y `GET /ventas/{id}`, prueba de concurrencia; pantalla de nueva venta y detalle.
- [x] 3. Lista y búsqueda: `GET /ventas`; pantalla de ventas y entrada en el menú del panel.
- [x] 4. Devoluciones: `V8`, bloqueo de la venta, `POST /ventas/{id}/devoluciones`, prueba de concurrencia; formulario en el detalle.
- [x] 5. Anulación: `V9` (`ANULACION`), `POST /ventas/{id}/anulacion`; formulario en el detalle y tipo nuevo en el historial de inventario.
- [ ] 6. Verificación manual de punta a punta (pendiente: la hace el usuario en el navegador). Documentación actualizada: README, `docs/02`, `docs/03` y `docs/04`.
