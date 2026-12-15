# Ventas y devoluciones

**Estado:** decisiones tomadas; el contrato de API y la persistencia se definen en el [plan técnico](plan.md).

## Alcance

El administrador registra ventas concretadas por distintos canales y devoluciones de unidades que pueden volver a venderse. Solo el administrador autenticado puede ejecutar estas operaciones; el backend debe comprobarlo.

## Venta

- Una venta contiene fecha y hora, nombre y teléfono del comprador, canal y uno o varios ítems. Los canales son WhatsApp, Instagram, presencial y otro.
- Cada ítem identifica una variante y su cantidad. El precio unitario es el vigente al momento de la venta; no se registran descuentos ni precios especiales para una venta puntual.
- Al confirmar, el sistema comprueba que haya stock suficiente para todas las variantes. Si alguna no alcanza, identifica el problema, no confirma la venta y no descuenta ninguna unidad.
- El registro de la venta y todos sus descuentos se completan juntos. Operaciones simultáneas no pueden descontar más stock del disponible.
- Cada ítem conserva históricamente nombre de la prenda, talle, color, cantidad, precio unitario y subtotal. El subtotal es cantidad por precio unitario y el total es la suma de subtotales. Las modificaciones posteriores del catálogo no alteran esos datos.
- El importe registrado puede diferir del cobrado si se acordó un descuento fuera del sistema.

## Anulación de una venta

El administrador puede anular una venta cargada por error y elige cuántas unidades reponer al stock por cada variante. Esta elección se realiza tanto si la venta tiene devoluciones registradas como si no. Para cada ítem, la cantidad seleccionada no puede superar la cantidad vendida menos las unidades ya devueltas. Al anular, el stock aumenta en las cantidades seleccionadas.

## Devolución

- El administrador busca la venta original y registra una devolución de uno o varios de sus ítems, con cantidad y motivo opcional.
- Se permiten devoluciones parciales, totales y varias devoluciones parciales sobre una venta. La suma devuelta de cada ítem no puede superar la cantidad vendida.
- Todas las unidades registradas como devueltas vuelven al stock de sus variantes. La devolución y la reposición deben completarse juntas y generar los movimientos correspondientes.
- No se registra el dinero devuelto ni las prendas que no vuelven al stock.

## Criterios de aceptación

- Una venta con stock suficiente se confirma y descuenta todas las cantidades; cada cambio queda en el historial de movimientos.
- Si una variante no tiene stock suficiente, ninguna parte de la venta queda confirmada ni se descuenta stock. Con una unidad disponible, dos ventas simultáneas de una unidad no pueden confirmarse ambas.
- Cambiar después el nombre, talle, color o precio del catálogo no modifica los datos históricos guardados en la venta.
- Varias devoluciones parciales pueden alcanzar la cantidad vendida, pero no superarla; cada devolución aceptada repone sus unidades y registra los movimientos.
- Al anular una venta, el administrador elige las unidades que se reponen por variante; el stock aumenta en esas cantidades. No puede elegir más unidades que las vendidas menos las ya devueltas.
- Si falla el registro o la reposición de una devolución, no queda una modificación parcial. Las operaciones privadas se rechazan sin autorización.

## Decisiones

- **Teléfono del comprador:** obligatorio, con el mismo formato y normalización que las consultas del carrito (`+549` y 10 dígitos).
- **Cantidades:** enteros de 1 en adelante, en ventas, devoluciones y anulaciones (en la anulación también se admite 0, para no reponer un ítem). El límite lo ponen el stock disponible o las unidades vendidas.
- **Variante repetida:** una venta no puede incluir dos líneas de la misma variante; se rechaza con un error claro.
- **Variantes vendibles:** cualquier variante existente, aunque su prenda esté en borrador o despublicada. Una variante con ventas tiene movimientos y por eso no se puede eliminar.
- **Fecha de la venta:** el momento en que se confirma; no se cargan fechas pasadas.
- **Confirmación en un paso:** el panel muestra un resumen con el total y, al confirmar, el backend registra la venta y descuenta el stock. No existen ventas en borrador.
- **Anulación:** la reposición genera movimientos de un tipo nuevo, `ANULACION`. La venta anulada sigue visible, marcada como anulada, y no admite devoluciones ni otra anulación.
- **Devolución:** al menos un ítem; motivo opcional de hasta 150 caracteres, que se copia a los movimientos de stock precedido por el número de venta (el motivo del movimiento admite 200).
- **Búsqueda de ventas:** lista paginada de la más reciente a la más antigua, con filtro por nombre o teléfono del comprador.

- **Operaciones simultáneas:** las ventas bloquean sus variantes según el ADR 0003. Las devoluciones y anulaciones bloquean además la venta (ADR 0005), para que dos operaciones sobre ella (por ejemplo, un doble envío desde el panel) no superen las unidades vendidas.

## Fuentes

[Requisitos](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-23, RF-27 y RF-29 a RF-39, RNF-08 y RNF-09; [dominio](../../docs/03%20-%20Dominio.md), secciones 7 a 10; [arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 9.2 a 9.4.
