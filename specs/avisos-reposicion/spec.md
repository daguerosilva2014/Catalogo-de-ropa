# Avisos de reposición

**Estado:** borrador; hay decisiones pendientes.

## Alcance

Un cliente sin cuenta puede solicitar un aviso para una variante agotada. El administrador consulta las solicitudes y contacta manualmente por WhatsApp cuando vuelve a haber stock. La solicitud y el aviso no reservan unidades ni garantizan disponibilidad.

## Solicitud

- El cliente ingresa nombre y número de WhatsApp y acepta recibir un aviso sobre la variante específica agotada.
- La solicitud guarda variante, nombre, número, fecha y hora y estado: pendiente o avisada.
- No se registra otra solicitud pendiente para el mismo número y variante; se informa al cliente que ya está anotado. La validación y normalización de números quedan pendientes.
- Una persona cuya solicitud fue marcada como avisada puede solicitar un nuevo aviso si la misma variante vuelve a agotarse.

## Gestión por el administrador

- El administrador puede consultar las solicitudes pendientes incluso mientras la variante está agotada. Cuando una variante vuelve a tener stock, el panel muestra sus solicitudes pendientes desde la más antigua. Se muestran todas aunque haya más interesados que unidades; el administrador decide a quién contactar.
- El administrador puede abrir WhatsApp con un mensaje preparado y debe enviarlo manualmente. Abrir la conversación no cambia el estado; después de enviar el mensaje, el administrador marca manualmente la solicitud como avisada.
- Si la variante vuelve a agotarse antes de contactar a todos, las solicitudes pendientes permanecen guardadas para una próxima reposición.
- Los datos de los interesados están disponibles únicamente para el administrador y se utilizan para gestionar los avisos. El backend protege las operaciones privadas.

## Criterios de aceptación

- Para una variante agotada, el cliente puede registrar una solicitud con nombre, número y aceptación. Se guardan la variante, fecha y hora y estado pendiente.
- Una segunda solicitud pendiente para el mismo número y variante no se registra y se informa al cliente. Una solicitud ya avisada permite una nueva solicitud si la variante vuelve a agotarse.
- Al reponerse una variante, se muestran todas sus solicitudes pendientes en orden de fecha, incluso si superan el número de unidades.
- Abrir WhatsApp no marca automáticamente una solicitud como avisada ni modifica stock. El administrador puede marcarla manualmente después de enviar el mensaje.
- Si el stock vuelve a cero, las solicitudes pendientes se conservan y el administrador puede consultarlas. Sus datos y las operaciones de gestión están protegidos frente a personas no autorizadas.

## Decisiones pendientes

- Formato y normalización de teléfonos, y límites o validaciones adicionales de la solicitud.
- Comportamiento ante cambios de publicación o eliminación de la variante.
- Contenido concreto del mensaje, contrato de API y persistencia.

## Fuentes

[Requisitos](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-40 a RF-47 y RNF-06; [dominio](../../docs/03%20-%20Dominio.md), sección 12; [arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 7 y 13.
