# Catálogo y carrito

**Estado:** aprobada. Plan técnico en [plan.md](plan.md).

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

1. El cliente puede agregar variantes disponibles, hasta 10 unidades por variante. La cantidad exacta de stock no se muestra ni se informa en la API pública; si las unidades pedidas no alcanzan, lo indica la verificación de la consulta. El carrito se mantiene mientras navega y al recargar la página, pero no al cerrar la pestaña o el navegador.
2. El carrito muestra producto, talle, color, cantidad, precio mostrado, subtotal y total estimado. No reserva ni descuenta stock.
3. Antes de abrir WhatsApp, se solicitan nombre y número de WhatsApp y se valida el formato del número. Esta validación no acredita que el número exista o pertenezca a esa persona.
4. El backend comprueba nuevamente stock y precios. Si falta stock, identifica la variante y pide ajustar el carrito, sin informar cuántas unidades hay. Si cambió un precio, muestra el valor actualizado para que el cliente lo revise antes de continuar. La comprobación no reserva unidades.
5. Con las condiciones verificadas, se abre WhatsApp con un mensaje que incluye nombre y número del cliente; nombre, talle, color, cantidad, precio unitario y subtotal de cada variante; total estimado y aclaración de que debe confirmarse la disponibilidad. El cliente envía el mensaje manualmente. El administrador puede cambiar el texto, incluida esa aclaración ([mensajes editables](../mensajes-editables/spec.md)); los datos de las prendas y el total siempre se incluyen.
6. Los intentos repetidos de generar consultas desde una misma conexión se limitan. No se guarda un historial de consultas ni se detectan duplicados por producto o variante.

## Criterios de aceptación

- Solo aparecen prendas publicadas; una prenda agotada sigue visible y las variantes agotadas se distinguen de las disponibles.
- El cliente puede navegar por categorías y filtrar por precio y talle. Al filtrar por talle, solo aparecen prendas con alguna variante disponible en ese talle; la tarjeta y el detalle muestran el precio común.
- No se permite agregar una variante agotada ni más de 10 unidades de una variante. El catálogo y su API no revelan la cantidad de stock. Agregar o consultar no modifica ni reserva stock.
- Si antes de generar el mensaje falta stock, se identifica la variante y se solicita ajustar el carrito. Si cambió el precio, se muestra el nuevo valor para revisión.
- El mensaje contiene todos los datos indicados; abrir WhatsApp no registra una venta ni confirma que se haya enviado el mensaje.
- La consulta no genera un historial guardado con los datos ingresados. El catálogo sigue disponible si WhatsApp no lo está.

## Decisiones

- **Teléfono:** se aceptan números de Argentina. El cliente ingresa el código de área y el número (10 dígitos en total); se admiten espacios, guiones, paréntesis, el prefijo internacional `+54 9` y el `0` inicial. El `15` no se admite, porque no se puede quitar sin conocer el largo del código de área: el mensaje de error lo explica con un ejemplo. El número se normaliza como `+549` seguido de los 10 dígitos. La misma regla se usará en los avisos de reposición.
- **Límite de consultas:** como máximo 10 intentos de generar una consulta cada 15 minutos por dirección IP, con el contador en memoria que ya usa el acceso al panel (válido mientras haya una sola instancia del backend). Cuenta cada intento, incluso los que se rechazan por stock o precio.
- **Variante que dejó de estar disponible:** si una variante del carrito se eliminó o su prenda dejó de estar publicada, la consulta la señala como «ya no está disponible» y el carrito ofrece quitarla, igual que cuando falta stock.
- **Precio cambiado:** el carrito se actualiza con el precio vigente y muestra un aviso. Para continuar, el cliente vuelve a solicitar la consulta, que se verifica de nuevo.
- **Mensaje:** lo arma el backend con los datos ya verificados, a partir de la plantilla que edita el administrador, y devuelve el enlace de WhatsApp. El número del negocio se configura en el servidor.
- **Stock privado:** el catálogo solo informa si cada variante está disponible, para no revelar las cantidades del negocio. Por eso el carrito no puede limitar la cantidad al stock exacto: admite hasta 10 unidades por variante y la consulta indica qué variante no alcanza. El requisito RF-10 («no superar el stock disponible») se cumple en esa verificación.
- **Filtros:** los aplica el backend, a partir de parámetros de la consulta.
- **Carrito:** se guarda en el almacenamiento de la pestaña (`sessionStorage`), así sobrevive a una recarga pero se pierde al cerrar la pestaña. Si el navegador no permite guardarlo, el carrito funciona igual, solo en memoria.

## Fuentes

[Requisitos](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-01 a RF-18 y RNF-12 a RNF-19; [dominio](../../docs/03%20-%20Dominio.md), secciones 2 a 7 y 11; [arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 8.4 y 13.
