# Mensajes de WhatsApp editables

**Estado:** implementado para la consulta de compra; ver el [plan técnico](plan.md).

## Alcance

El administrador puede modificar desde el panel el texto del mensaje de **consulta de compra**, el que el cliente envía desde el carrito.

El mensaje del aviso de reposición se agregará cuando se implemente [avisos de reposición](../avisos-reposicion/spec.md), con los marcadores `{nombre}`, `{prenda}`, `{talle}` y `{color}` (obligatorio `{prenda}`).

## Plantilla

- El administrador edita el texto completo y usa **marcadores** que el sistema reemplaza por los datos de la consulta:
  - `{nombre}`: nombre del cliente.
  - `{telefono}`: su número normalizado.
  - `{productos}`: la lista de prendas, una por línea, con el formato fijo actual (`- Remera básica, talle M, color Negro: 2 × $ 20.000,00 = $ 40.000,00`).
  - `{total}`: el total estimado.
- `{productos}` y `{total}` son obligatorios: sin ellos el negocio no sabe qué se consulta.
- Un marcador desconocido (por ejemplo, `{precio}`) se rechaza con un mensaje que lista los marcadores válidos. Un mismo marcador puede aparecer más de una vez.
- El texto tiene entre 1 y 1000 caracteres. Con hasta 30 prendas en el carrito, el enlace de WhatsApp sigue teniendo un largo razonable.
- Los datos del cliente se insertan tal cual, sin volver a interpretarse: si alguien escribe `{total}` como nombre, el mensaje muestra ese texto literal y no el total.

## Texto original

Mientras el administrador no lo modifique, se usa el texto actual:

```
Hola, soy {nombre} ({telefono}). Quiero consultar por:
{productos}
Total estimado: {total}
Entiendo que la disponibilidad se tiene que confirmar.
```

El administrador puede volver a este texto en cualquier momento.

## Vista previa

Junto al texto guardado, el panel muestra cómo se ve con datos de ejemplo: un cliente y dos prendas inventados.

## Criterios de aceptación

- Sin cambios del administrador, la consulta genera exactamente el mismo mensaje que antes.
- El administrador guarda un texto nuevo y la próxima consulta del carrito lo usa.
- Un texto sin `{productos}` o sin `{total}`, con un marcador desconocido, vacío o de más de 1000 caracteres se rechaza con un mensaje claro y no cambia el texto vigente.
- Volver al texto original lo restablece.
- Solo el administrador autenticado puede ver y modificar la plantilla.
