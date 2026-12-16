# ADR 0004: Almacenamiento de las fotos fuera de la base de datos

- **Estado:** aceptada
- **Fecha:** 2026-12-09

## Contexto

Cada prenda tiene fotos por color. Los archivos pesan hasta 5 MB y se muestran en el catálogo público. En producción se usará Cloudflare R2 ([arquitectura](../arquitectura.md)), pero en desarrollo y en las pruebas no conviene depender de un servicio externo. Además, el archivo y su referencia en PostgreSQL no se pueden guardar en una misma transacción: una falla entre los dos pasos puede dejar una foto a medias.

## Decisión

- La base guarda solo la **referencia** (`foto`: prenda, color, clave y tipo); el archivo va a un almacenamiento de imágenes.
- `AlmacenamientoImagenes` es una interfaz con `guardar` y `eliminar`. La implementación de desarrollo, `AlmacenamientoLocal`, usa una carpeta configurable (`APP_IMAGENES_DIRECTORIO`). Spring la sirve públicamente en `/imagenes/**`. En el despliegue se agregará la implementación de R2.
- La dirección pública de cada foto es `app.imagenes.url-base` más la clave. Con R2 solo cambia esa propiedad.
- La **clave** del archivo es un UUID más la extensión del tipo detectado. Nunca se usa el nombre que envía el usuario, así se evitan nombres repetidos, caracteres problemáticos y rutas como `../`.
- El tipo se comprueba por la **firma de los primeros bytes** (JPEG, PNG o WebP), no por la extensión ni por el tipo que declara el navegador. No hace falta agregar dependencias.
- El tamaño máximo (5 MB) lo aplica Spring al recibir el archivo (`spring.servlet.multipart.max-file-size`) y responde 413.
- **Orden para evitar fallas parciales:** al cargar, primero el archivo y después la referencia; si falla la referencia, se borra el archivo. Al eliminar, primero la referencia y después el archivo; si no se puede borrar el archivo, se registra en los logs. Por eso `Fotos` no usa `@Transactional`: cada operación del repositorio confirma su transacción dentro del `try` que compensa.

## Alternativas consideradas

- **Guardar las imágenes en PostgreSQL (`bytea`):** resolvería la consistencia con una sola transacción, pero agranda la base y sus copias de seguridad, y cada imagen del catálogo pasaría por el backend.
- **Usar R2 también en desarrollo:** el entorno local sería más parecido a producción, pero requiere credenciales y conexión para programar y para ejecutar las pruebas.
- **Detectar el tipo con una biblioteca (por ejemplo, Apache Tika):** reconoce muchos formatos, pero solo se necesitan tres firmas simples.

## Consecuencias

- Si falla el borrado de un archivo, queda sin uso: nunca hay una referencia sin su archivo. No hay limpieza automática de los archivos sin uso; se pueden identificar con los logs.
- La carpeta local no sirve en un servidor sin disco persistente. Por eso R2 es necesario en el despliegue.
- Las fotos son públicas aunque la prenda sea un borrador, si alguien conoce su dirección. La clave aleatoria hace que adivinarla sea, en la práctica, imposible.
- Las pruebas usan una carpeta temporal y dobles de prueba para simular fallas del almacenamiento y de la base.
