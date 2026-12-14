# Tareas: ventas y devoluciones

Cada tarea deja el proyecto compilando y con sus pruebas pasando, e incluye su pantalla para poder probarla.

- [x] 1. Mover `Telefono` y `TelefonoArgentino` (y su prueba) de `catalogo` a `comun`.
- [x] 2. Confirmar ventas: `V7`, entidades, operaciones nuevas de `OperacionesDeStock`, `POST /ventas` y `GET /ventas/{id}`, prueba de concurrencia; pantalla de nueva venta y detalle (el menú enlaza a "Nueva venta" hasta que exista la lista).
- [ ] 3. Lista y búsqueda: `GET /ventas`; pantalla de ventas y entrada en el menú del panel.
- [ ] 4. Devoluciones: `V8`, bloqueo de la venta, `POST /ventas/{id}/devoluciones`, prueba de concurrencia; formulario en el detalle.
- [ ] 5. Anulación: `V9` (`ANULACION`), `POST /ventas/{id}/anulacion`; formulario en el detalle y tipo nuevo en el historial de inventario.
- [ ] 6. Verificación manual de punta a punta; actualizar README y `docs/04 - Arquitectura.md`.
