# Administración de productos e inventario

**Estado:** decisiones propuestas; plan técnico en [plan.md](plan.md).

## Objetivo y alcance

Permitir que el administrador mantenga categorías, prendas, variantes, precios y fotos, y registre los cambios de stock. Las operaciones de administración son privadas y deben estar protegidas en el backend.

Esta especificación cubre la carga inicial, los ingresos y los ajustes manuales. Las ventas y devoluciones también generan movimientos de stock, pero sus flujos se detallarán en sus propias especificaciones.

## Productos y variantes

- El administrador puede crear y modificar categorías y prendas. Cada prenda pertenece a una categoría y tiene nombre, descripción, variantes y fotos por color.
- Una variante corresponde a una combinación de producto, talle y color. Los talles de la primera versión son S, M, L, XL y XXL. Todas las variantes de una misma prenda tienen el mismo precio; cada variante tiene su propio stock.
- Un mismo color de una prenda puede tener varias fotos, compartidas por sus variantes de ese color.
- El administrador puede modificar el precio de una prenda para todas sus variantes. El nuevo valor se refleja en el catálogo; no cambian los datos históricos de las ventas.

### Publicación

El administrador puede guardar una prenda como borrador, publicarla y despublicarla. Los borradores y las prendas despublicadas no aparecen en el catálogo público. Una prenda despublicada conserva sus datos e historial en el panel.

Una prenda publicada permanece visible aunque esté agotada. Se considera agotada cuando ninguna de sus variantes tiene unidades disponibles.

Para publicar una prenda, debe tener nombre, descripción, categoría, al menos una variante con precio y al menos una foto por cada color de sus variantes. Estos requisitos se aplican al publicar; el administrador puede guardar una prenda incompleta como borrador.

### Fotos

El administrador carga y administra las fotos desde el panel. En producción se almacenan en Cloudflare R2 y la base de datos conserva las referencias necesarias para asociarlas al producto y color. En desarrollo se puede utilizar almacenamiento local.

El backend valida el tipo y tamaño de los archivos; los límites concretos están pendientes. Si la carga falla, se informa el error y la foto no se presenta como cargada correctamente. También queda pendiente definir cómo resolver una falla parcial entre el almacenamiento de la imagen y el guardado de su referencia.

## Inventario

El stock se controla por variante y nunca puede quedar negativo. La disponibilidad del catálogo refleja el stock registrado.

### Carga inicial e ingreso

Al crear una prenda, el administrador puede indicar el stock inicial de cada variante. También puede registrar ingresos de mercadería para aumentar el stock de las variantes correspondientes.

### Ajuste manual

Cuando el stock registrado no coincide con la mercadería disponible, el administrador puede indicar la cantidad correcta y debe registrar el motivo. El sistema conserva la corrección en el historial. El ajuste no puede dejar stock negativo.

### Historial de movimientos

El administrador puede consultar los movimientos de carga inicial, ingreso, venta, devolución y ajuste. Cada movimiento muestra la variante, fecha y hora, tipo de operación, cambio en la cantidad, stock resultante y motivo cuando corresponda. En los ajustes manuales el motivo es obligatorio.

## Criterios de aceptación

- Un administrador autenticado puede crear y modificar categorías, prendas, variantes, precios y fotos; una persona sin autorización no puede ejecutar estas operaciones en el backend.
- Para publicar, la prenda debe tener nombre, descripción, categoría, al menos una variante con precio y al menos una foto por cada color de sus variantes. Si falta alguno de esos datos, no se publica; puede guardarse incompleta como borrador.
- Un borrador no aparece en el catálogo; al publicar una prenda aparece, y al despublicarla deja de aparecer sin perder sus datos e historial.
- Una prenda publicada sin unidades en ninguna variante permanece visible y se indica como agotada. Si alguna variante tiene stock, no se indica que la prenda esté agotada en su totalidad.
- Las variantes de un producto tienen el mismo precio y pueden tener cantidades diferentes; las fotos de un producto y color pueden compartirse entre sus variantes de ese color.
- Una carga inicial, ingreso o ajuste modifica el stock de la variante correspondiente y queda reflejado en el historial. El ajuste exige motivo y no permite stock negativo.
- El historial muestra los datos de cada movimiento indicados en esta especificación, incluidos los originados por ventas y devoluciones.
- Si falla la carga de una foto, se informa el error y no se presenta como cargada correctamente.
- Un cambio de precio en el catálogo no modifica el precio histórico de un ítem de venta.

## Decisiones

### Datos y validaciones

- **Precio:** pertenece a la prenda, no a cada variante, así todas sus variantes tienen siempre el mismo precio. En pesos, con hasta 2 decimales y mayor que cero. Puede faltar en un borrador.
- **Categoría:** nombre obligatorio de hasta 50 caracteres. No puede repetirse sin distinguir mayúsculas («Remeras» y «remeras» son la misma).
- **Prenda:** el nombre es obligatorio incluso en borrador, con hasta 120 caracteres, y puede repetirse. La descripción admite hasta 2000 caracteres. La descripción, la categoría y el precio pueden faltar en un borrador.
- **Color:** texto libre de 1 a 30 caracteres, sin espacios al principio ni al final. Una prenda no puede tener dos variantes con el mismo talle y color (sin distinguir mayúsculas). Un color se puede renombrar en toda la prenda, por ejemplo para corregir un error de tipeo: el cambio alcanza a sus variantes y fotos.
- **Variante:** el talle y el color no se modifican. Si están mal, se renombra el color o se elimina la variante y se crea otra.
- **Cantidades:** son números enteros. El stock inicial es 0 o más; un ingreso, entre 1 y 100.000. Un ajuste indica la cantidad final (0 o más) y un motivo obligatorio de hasta 200 caracteres.

### Eliminación de datos con historia

- Una categoría solo se elimina si no tiene prendas.
- Una variante solo se elimina si no tiene movimientos de stock.
- Las prendas no se eliminan: se despublican.
- Las fotos se pueden eliminar, salvo la última de un color en una prenda publicada.
- Si algo no se puede eliminar, el sistema lo explica y no cambia nada.

### Prendas publicadas

Una prenda publicada debe seguir cumpliendo los requisitos de publicación. Se rechaza cualquier cambio que la deje incompleta: quitarle la categoría, el precio o la descripción, eliminar su última variante, eliminar la última foto de un color con variantes o agregar una variante de un color sin fotos. Las fotos se asocian a la prenda y al color, no a las variantes, así que se pueden cargar las fotos de un color nuevo antes de crear sus variantes. Una prenda despublicada se puede volver a publicar si cumple los requisitos.

### Stock sin cambios

Un stock inicial de 0 no genera movimiento. Un ajuste a la misma cantidad que el stock actual se rechaza, porque no corrige nada.

### Fotos

Se aceptan JPEG, PNG y WebP de hasta 5 MB. El tipo se comprueba por el contenido del archivo, no por la extensión. Para evitar fallas parciales, primero se guarda el archivo y después su referencia en la base. Si falla la base, se borra el archivo. Al eliminar una foto, primero se borra la referencia y después el archivo. Si no se puede borrar un archivo, queda sin uso y se registra en los logs. En desarrollo las fotos se guardan en una carpeta local; Cloudflare R2 se configura en la etapa de despliegue.

### Concurrencia del stock

Cada operación de stock bloquea la fila de la variante (`SELECT ... FOR UPDATE`) hasta terminar su transacción: una operación simultánea espera y trabaja con el stock ya actualizado. Además, la base rechaza un stock negativo como última protección. Cuando una operación toque varias variantes, como las ventas, las bloqueará en orden de identificador para que dos operaciones no queden esperándose entre sí (*deadlock*).

## Fuentes

- [Visión y alcance](../../docs/01%20-%20Visión%20y%20alcance%20del%20proyecto.md), secciones 6.3 y 6.4.
- [Requisitos y reglas de negocio](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-02, RF-04 a RF-09 y RF-19 a RF-28.
- [Modelo de dominio](../../docs/03%20-%20Dominio.md), secciones 2 a 8.
- [Arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 7, 9 y 11.
- [Plan de desarrollo](../../docs/05%20-%20Plan%20de%20desarrollo.md), etapa 3.
