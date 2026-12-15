# Avisos de reposición

**Estado:** pospuesto (2026-12-14). Las decisiones están tomadas y el [plan técnico](plan.md) está escrito, pero la implementación se retoma más adelante.

## Alcance

Un cliente sin cuenta puede solicitar un aviso para una variante agotada. El administrador consulta las solicitudes y contacta manualmente por WhatsApp cuando vuelve a haber stock. La solicitud y el aviso no reservan unidades ni garantizan disponibilidad.

## Solicitud

- El cliente ingresa nombre y número de WhatsApp y acepta recibir un aviso sobre la variante específica agotada.
- Solo se puede solicitar para una variante sin stock de una prenda publicada.
- La solicitud guarda variante, nombre, número, fecha y hora y estado: pendiente o avisada.
- No se registra otra solicitud pendiente para el mismo número y variante; se informa al cliente que ya está anotado.
- Una persona cuya solicitud fue marcada como avisada puede solicitar un nuevo aviso si la misma variante vuelve a agotarse.
- **Validaciones:** el nombre es obligatorio, de hasta 60 caracteres; el teléfono sigue la misma regla y normalización que el carrito y las ventas (`+549` y 10 dígitos, ver `specs/catalogo-y-carrito/spec.md`); la aceptación es obligatoria.
- **Límite de intentos:** 10 solicitudes cada 15 minutos por dirección IP, contando también las rechazadas, como las consultas por WhatsApp. Al superarlo, la API responde `429`.

## Gestión por el administrador

- El administrador puede consultar las solicitudes pendientes incluso mientras la variante está agotada. Cuando una variante vuelve a tener stock, el panel muestra sus solicitudes pendientes desde la más antigua. Se muestran todas aunque haya más interesados que unidades; el administrador decide a quién contactar.
- El administrador puede abrir WhatsApp con un mensaje preparado y debe enviarlo manualmente. Abrir la conversación no cambia el estado; después de enviar el mensaje, el administrador marca manualmente la solicitud como avisada.
- Si la variante vuelve a agotarse antes de contactar a todos, las solicitudes pendientes permanecen guardadas para una próxima reposición.
- Los datos de los interesados están disponibles únicamente para el administrador y se utilizan para gestionar los avisos. El backend protege las operaciones privadas.

## Cambios en el catálogo

- **Despublicar una prenda:** sus solicitudes pendientes se conservan y el panel las sigue mostrando, indicando que la prenda no está publicada. Mientras no esté publicada, nadie puede registrar solicitudes nuevas.
- **Eliminar una variante:** no se permite si tiene solicitudes de aviso; se informa el motivo, como ocurre con las variantes que tienen movimientos de stock.

## Mensaje

En esta funcionalidad el mensaje es fijo:

> ¡Hola, Ana! Volvió a entrar Remera Lisa en talle M, color negro, que nos pediste que te avisáramos. Si te interesa, respondé este mensaje. Las unidades no quedan reservadas.

Que el administrador pueda editar este mensaje y el de la consulta del carrito es una funcionalidad posterior: [mensajes editables](../mensajes-editables/spec.md).

## Criterios de aceptación

- Para una variante agotada, el cliente puede registrar una solicitud con nombre, número y aceptación. Se guardan la variante, fecha y hora y estado pendiente.
- Una segunda solicitud pendiente para el mismo número y variante no se registra y se informa al cliente. Una solicitud ya avisada permite una nueva solicitud si la variante vuelve a agotarse.
- No se puede solicitar un aviso para una variante con stock ni para una prenda no publicada.
- Al reponerse una variante, se muestran todas sus solicitudes pendientes en orden de fecha, incluso si superan el número de unidades.
- Abrir WhatsApp no marca automáticamente una solicitud como avisada ni modifica stock. El administrador puede marcarla manualmente después de enviar el mensaje.
- Si el stock vuelve a cero, las solicitudes pendientes se conservan y el administrador puede consultarlas. Sus datos y las operaciones de gestión están protegidos frente a personas no autorizadas.
- Una variante con solicitudes de aviso no se puede eliminar.

## Fuentes

[Requisitos](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-40 a RF-47 y RNF-06; [dominio](../../docs/03%20-%20Dominio.md), sección 12; [arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 7 y 13.
