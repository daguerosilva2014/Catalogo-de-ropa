# Tareas: productos e inventario

Cada tarea deja el proyecto compilando y con sus pruebas pasando, e incluye su pantalla para poder probarla.

- [x] 1. Base: `ManejadorDeErrores` (validaciones en español; `404` y `409` pasan a la tarea 2); `estilos.css` y `DisenioPanel` con menú.
- [x] 2. Categorías: `V3`, entidad, API (con las respuestas `404` y `409`) y pruebas; pantalla de categorías.
- [x] 3. Prendas: `V4`, crear y modificar en borrador, impedir eliminar una categoría con prendas, listar y ver detalle; pantallas de lista y formulario.
- [x] 4. Variantes: `V5`, alta con stock inicial (movimiento `CARGA_INICIAL`), eliminación y renombre de color; sección de variantes.
- [x] 5. Stock: `OperacionesDeStock` con bloqueo pesimista, ingresos, ajustes, historial y prueba de concurrencia; pantalla; ADR 0003 (concurrencia del stock).
- [x] 6. Fotos: `V6`, `AlmacenamientoLocal`, validación por contenido, compensación ante fallas y `/imagenes/**`; sección de fotos; ADR 0004 (almacenamiento de imágenes).
- [ ] 7. Publicación: publicar o despublicar con su validación y protección de las prendas publicadas (incluye rechazar cambios de datos generales que las dejen incompletas); controles en la pantalla.
- [ ] 8. Verificación manual de punta a punta; actualizar README, `docs/03 - Dominio.md` (precio en la prenda) y `docs/04 - Arquitectura.md`.
