# **03 — Modelo de dominio**

## **1\. Propósito**

Este documento describe los conceptos principales del negocio, sus responsabilidades y las relaciones entre ellos. Sirve como base para diseñar e implementar el sistema.

El modelo no define todavía las tablas de la base de datos ni las clases de código.

## **2\. Categoría**

Una **categoría** agrupa productos del mismo tipo para organizarlos en el catálogo.

Ejemplos: remeras, pantalones, buzos y camperas.

Cada producto pertenece a **una sola categoría**. Una categoría puede agrupar varios productos.

## **3\. Producto**

Un **producto** representa una prenda ofrecida por el emprendimiento. Por ejemplo: «Remera básica oversize».

Sus datos generales son:

* Nombre.  
* Descripción.  
* Categoría.  
* Precio, común a todas sus variantes.  
* Estado de publicación.  
* Variantes.  
* Fotos asociadas a sus colores.

Un producto puede tener varias variantes de talle y color. Se considera agotado cuando ninguna de ellas tiene stock disponible.

El precio pertenece al producto y no a cada variante: así todas sus variantes tienen siempre el mismo precio. Un cambio de precio se refleja en el catálogo, pero no modifica el precio registrado en las ventas anteriores.

### **Estado de publicación**

Un producto puede estar:

* **En borrador:** se está preparando y todavía no aparece en el catálogo.  
* **Publicado:** aparece en el catálogo, incluso si está agotado.  
* **Despublicado:** deja de mostrarse en el catálogo, pero conserva sus datos e historial.

Un producto en borrador puede estar incompleto. Para publicarlo debe tener nombre, descripción, categoría, precio, al menos una variante y al menos una foto por cada color de sus variantes. Mientras está publicado, no se permiten cambios que lo dejen sin alguno de esos datos.

## **4\. Talle**

El **talle** indica el tamaño de una prenda. En esta primera versión se utilizarán los siguientes valores:

**S, M, L, XL y XXL.**

## **5\. Color y fotos**

El **color** identifica una opción de apariencia de un producto, por ejemplo negro o blanco.

Cada color de un producto puede tener una o varias fotos. Esas fotos pueden utilizarse para mostrar las distintas variantes de ese producto en el mismo color. Las fotos se asocian al producto y al color, no a una variante, por lo que pueden cargarse antes de crear las variantes de ese color.

Por ejemplo, las variantes «negro M» y «negro L» de una remera pueden compartir las fotos de la remera negra.

## **6\. Variante**

Una **variante** es una combinación específica de producto, talle y color.

Cada variante tiene:

* Producto.  
* Talle.  
* Color.  
* Stock disponible.

Su precio es el del producto. Las variantes de un mismo producto pueden tener cantidades de stock diferentes.

Ejemplo:

| Producto | Color | Talle | Precio (del producto) | Stock |
| ----- | ----- | ----- | ----- | ----- |
| Remera básica | Negro | M | \$20.000 | 3 |
| Remera básica | Negro | L | \$20.000 | 0 |
| Remera básica | Blanco | M | \$20.000 | 2 |

En este ejemplo, la variante negra talle L está agotada, pero el producto continúa disponible porque otras variantes tienen unidades.

## **7\. Stock**

El **stock** es la cantidad de unidades disponibles de una variante.

El stock aumenta cuando:

* Se carga la cantidad inicial.  
* Se registra un ingreso de mercadería.  
* Se registra una devolución.  
* Se anula una venta y el administrador elige reponer unidades.  
* Se realiza un ajuste manual que aumenta la cantidad.

El stock disminuye cuando:

* Se confirma una venta.  
* Se realiza un ajuste manual que reduce la cantidad.

El stock de una variante no puede quedar negativo.

Agregar una variante al carrito, enviar una consulta o solicitar un aviso de reposición no reserva ni modifica el stock.

## **8\. Movimiento de stock**

Un **movimiento de stock** registra un cambio en la cantidad disponible de una variante.

Cada movimiento permite identificar:

* La variante afectada.  
* La fecha y hora.  
* El tipo de operación.  
* El cambio en la cantidad.  
* El stock resultante.  
* El motivo, cuando corresponda.

Los movimientos pueden originarse por una carga inicial, un ingreso de mercadería, una venta, una devolución, la anulación de una venta o un ajuste manual.

En los ajustes manuales se deberá registrar el motivo de la corrección.

## **9\. Venta**

Una **venta** representa una compra concretada que el administrador registra en el sistema.

Una venta contiene:

* Fecha y hora.  
* Nombre y teléfono del comprador.  
* Canal por el que se concretó.  
* Uno o varios ítems de venta.  
* Total calculado a partir de los ítems.

Los canales disponibles son **WhatsApp, Instagram, presencial y otro**.

Al confirmar una venta, se descuenta el stock de todas las variantes incluidas. Si alguna no tiene cantidad suficiente, la venta no se confirma y no se descuenta ninguna unidad.

Una venta está **confirmada** o **anulada**. No existen ventas en borrador: se registran ya confirmadas. Si se cargó por error, el administrador la anula y elige cuántas unidades de cada ítem vuelven al stock (como máximo, las vendidas menos las devueltas). La venta anulada se conserva y no admite devoluciones.

### **9.1. Ítem de venta**

Un **ítem de venta** representa una variante vendida dentro de una venta. Contiene:

* La variante correspondiente.  
* El nombre de la prenda, talle y color registrados al venderla.  
* La cantidad vendida.  
* El precio unitario vigente en ese momento.  
* El subtotal.

El subtotal se calcula multiplicando la cantidad por el precio unitario. El total de la venta es la suma de sus subtotales.

Los datos históricos del ítem se conservan aunque después se modifiquen el nombre, talle, color o precio en el catálogo.

El precio registrado es el que figuraba en el sistema al momento de la venta. Si el administrador acuerda un descuento por fuera, el total del sistema puede diferir del importe efectivamente cobrado.

## **10\. Devolución**

Una **devolución** representa el registro de una o varias unidades de una venta que el administrador acepta nuevamente para vender.

Una devolución contiene:

* La venta original.  
* Fecha y hora.  
* Motivo opcional.  
* Uno o varios ítems de devolución.

Al registrarla, las unidades devueltas vuelven al stock de sus variantes.

Se permiten devoluciones parciales y totales, así como varias devoluciones sobre una misma venta.

En esta primera versión solo se registran mediante esta funcionalidad las prendas que pueden volver a venderse.

### **10.1. Ítem de devolución**

Un **ítem de devolución** indica qué parte de la venta original se devuelve y en qué cantidad.

Contiene:

* Una referencia al ítem de venta.  
* La cantidad devuelta.

La cantidad total devuelta de un ítem, sumando todas sus devoluciones, no puede superar la cantidad vendida.

## **11\. Carrito**

Un **carrito** reúne las variantes que un cliente desea consultar.

Cada ítem del carrito representa una variante y contiene:

* Producto, talle y color seleccionados.  
* Cantidad.  
* Precio mostrado.  
* Subtotal.

El carrito permite mostrar un total estimado y preparar la consulta por WhatsApp.

No representa una venta ni reserva o descuenta stock. Antes de abrir WhatsApp, el sistema debe comprobar nuevamente la disponibilidad y los precios.

El nombre y el número que el cliente ingresa para preparar el mensaje no se guardan como una consulta en el sistema.

## **12\. Solicitud de aviso de reposición**

Una **solicitud de aviso de reposición** representa el interés de una persona por una variante agotada.

Contiene:

* La variante solicitada.  
* Nombre y número de WhatsApp de la persona.  
* Fecha y hora de la solicitud.  
* Estado: pendiente o avisada.

El administrador puede consultar las solicitudes pendientes también mientras la variante está agotada. Cuando vuelve a tener stock, puede verlas ordenadas desde la más antigua, contactar manualmente a las personas y marcar cada solicitud como avisada.

No puede existir más de una solicitud pendiente para el mismo número y la misma variante. Una persona ya avisada podrá solicitar un nuevo aviso si la variante vuelve a agotarse.

La solicitud no reserva stock.

## **13\. Administrador**

El **administrador** es el dueño del emprendimiento y el único usuario autorizado a operar el panel privado.

Sus responsabilidades incluyen:

* Administrar productos, categorías, variantes, precios y fotos.  
* Registrar ingresos y ajustes de stock.  
* Confirmar ventas y registrar devoluciones.  
* Consultar el historial de movimientos.  
* Contactar a las personas que solicitaron avisos de reposición.

## **14\. Relaciones principales**

classDiagram  
    class Categoria  
    class Producto {  
        nombre  
        descripcion  
        precio  
        estadoPublicacion  
    }  
    class Variante {  
        talle  
        color  
        stockDisponible  
    }  
    class Foto {  
        color  
    }  
    class MovimientoStock {  
        fechaHora  
        tipo  
        cambioCantidad  
        stockResultante  
        motivo  
    }  
    class Venta {  
        fechaHora  
        nombreComprador  
        telefonoComprador  
        canal  
        total  
    }  
    class ItemVenta {  
        nombreProductoHistorico  
        talleHistorico  
        colorHistorico  
        cantidad  
        precioUnitario  
        subtotal  
    }  
    class Devolucion {  
        fechaHora  
        motivoOpcional  
    }  
    class ItemDevolucion {  
        cantidad  
    }  
    class Carrito  
    class ItemCarrito {  
        cantidad  
        precioMostrado  
        subtotal  
    }  
    class SolicitudAviso {  
        nombre  
        telefono  
        fechaHora  
        estado  
    }  
    class Administrador

    Categoria "1" \--\> "0..\*" Producto : agrupa  
    Producto "1" \--\> "0..\*" Variante : tiene  
    Producto "1" \--\> "0..\*" Foto : muestra por color  
    Variante "1" \--\> "0..\*" MovimientoStock : registra  
    Variante "1" \--\> "0..\*" SolicitudAviso : recibe

    Venta "1" \--\> "1..\*" ItemVenta : contiene  
    ItemVenta "\*" \--\> "1" Variante : corresponde a  
    Venta "1" \--\> "0..\*" Devolucion : admite  
    Devolucion "1" \--\> "1..\*" ItemDevolucion : contiene  
    ItemDevolucion "\*" \--\> "1" ItemVenta : devuelve

    Carrito "1" \--\> "0..\*" ItemCarrito : contiene  
    ItemCarrito "\*" \--\> "1" Variante : consulta

    Administrador \--\> Producto : administra  
    Administrador \--\> Venta : registra  
    Administrador \--\> Devolucion : registra  
    Administrador \--\> SolicitudAviso : gestiona

## **15\. Reglas generales del dominio**

1. Cada producto pertenece a una categoría.  
2. Cada variante corresponde a un producto y a una combinación de talle y color.  
3. El precio pertenece al producto, así que todas sus variantes tienen el mismo precio; el stock se controla por variante.  
4. El stock no puede ser negativo.  
5. Una venta sólo puede confirmarse si hay stock suficiente para todas sus variantes.  
6. Una devolución no puede superar la cantidad vendida.  
7. Las unidades registradas como devueltas vuelven al stock.  
8. El carrito y los avisos no reservan unidades.  
9. Una prenda se considera agotada cuando ninguna de sus variantes tiene stock.  
10. Los datos históricos de una venta no cambian cuando se modifica el catálogo.  
11. Una misma persona no puede tener dos avisos pendientes para la misma variante.

