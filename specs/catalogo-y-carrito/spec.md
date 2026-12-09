# Catálogo y carrito

**Estado:** borrador; hay decisiones pendientes.

## Alcance

El cliente puede consultar prendas publicadas, explorar categorías, filtrar por precio y talle, seleccionar variantes y preparar una consulta por WhatsApp sin crear una cuenta. Los envíos y retiros se acuerdan por WhatsApp.

## Catálogo

- Cada prenda pertenece a una categoría y puede tener variantes de talle y color. Los talles son S, M, L, XL y XXL; todas las variantes de una prenda tienen el mismo precio y cada una tiene su propio stock.
- Las fotos corresponden al producto y color. El detalle muestra las opciones y su disponibilidad; una variante sin unidades figura como «sin stock».
- Una prenda publicada permanece visible aunque esté agotada. Se muestra como «sin stock» si ninguna variante tiene unidades; si alguna tiene stock, no se presenta como agotada en su totalidad.
- La tarjeta y el detalle muestran el precio común de la prenda, igual para todas sus variantes.
- El cliente puede navegar por categoría y filtrar por precio y talle. Al filtrar por talle, se muestran las prendas con al menos una variante disponible en ese talle.
- La disponibilidad no debe comunicarse solo mediante color. La interfaz debe ser accesible con teclado y adaptarse a celulares y computadoras.

## Carrito y consulta

1. El cliente puede agregar variantes disponibles sin superar el stock disponible en ese momento. El carrito se mantiene mientras navega y no se persiste al cerrar la página.
2. El carrito muestra producto, talle, color, cantidad, precio mostrado, subtotal y total estimado. No reserva ni descuenta stock.
3. Antes de abrir WhatsApp, se solicitan nombre y número de WhatsApp y se valida el formato del número. Esta validación no acredita que el número exista o pertenezca a esa persona.
4. El backend comprueba nuevamente stock y precios. Si falta stock, identifica la variante y pide ajustar el carrito. Si cambió un precio, muestra el valor actualizado para que el cliente lo revise antes de continuar. La comprobación no reserva unidades.
5. Con las condiciones verificadas, se abre WhatsApp con un mensaje que incluye nombre y número del cliente; nombre, talle, color, cantidad, precio unitario y subtotal de cada variante; total estimado y aclaración de que debe confirmarse la disponibilidad. El cliente envía el mensaje manualmente.
6. Los intentos repetidos de generar consultas desde una misma conexión se limitan. No se guarda un historial de consultas ni se detectan duplicados por producto o variante.

## Criterios de aceptación

- Solo aparecen prendas publicadas; una prenda agotada sigue visible y las variantes agotadas se distinguen de las disponibles.
- El cliente puede navegar por categorías y filtrar por precio y talle. Al filtrar por talle, solo aparecen prendas con alguna variante disponible en ese talle; la tarjeta y el detalle muestran el precio común.
- No se permite agregar una variante agotada ni una cantidad superior al stock observado. Agregar o consultar no modifica ni reserva stock.
- Si antes de generar el mensaje falta stock, se identifica la variante y se solicita ajustar el carrito. Si cambió el precio, se muestra el nuevo valor para revisión.
- El mensaje contiene todos los datos indicados; abrir WhatsApp no registra una venta ni confirma que se haya enviado el mensaje.
- La consulta no genera un historial guardado con los datos ingresados. El catálogo sigue disponible si WhatsApp no lo está.

## Decisiones pendientes

- Validación y normalización del teléfono, límites de intentos y su mecanismo.
- Comportamiento cuando una variante del carrito deja de estar publicada o deja de existir, y forma de confirmar la revisión de un precio cambiado.
- Contrato de API y tratamiento de errores.

## Fuentes

[Requisitos](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-01 a RF-18 y RNF-12 a RNF-19; [dominio](../../docs/03%20-%20Dominio.md), secciones 2 a 7 y 11; [arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 8.4 y 13.
