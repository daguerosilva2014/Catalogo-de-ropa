# **01 — Visión y alcance del proyecto**

## **1\. Contexto**

El emprendimiento vende ropa por distintos canales, entre ellos WhatsApp, Instagram y la venta presencial. Actualmente, el dueño controla la mercadería de forma manual según las prendas que tiene en su casa.

Esta forma de trabajo puede dificultar el seguimiento de las unidades disponibles y la actualización de la información que reciben los clientes. Además, las consultas llegan por distintos medios y no existe un catálogo centralizado donde las personas puedan ver las prendas antes de comunicarse.

## **2\. Problema**

El emprendimiento necesita una forma sencilla de:

* Mostrar las prendas, sus precios y su disponibilidad.  
* Centralizar las consultas de los clientes en WhatsApp.  
* Mantener un registro actualizado del stock.  
* Registrar las ventas y devoluciones realizadas por distintos canales.  
* Recordar qué personas están interesadas en variantes agotadas.

## **3\. Visión del producto**

Desarrollar un sistema web que permita a los clientes consultar un catálogo de ropa y preparar una consulta por WhatsApp, mientras el dueño administra los productos y controla el stock desde un panel privado.

El sistema buscará facilitar el trabajo cotidiano del emprendimiento y ofrecer información clara a los clientes sobre las prendas disponibles.

También formará parte del portfolio profesional del desarrollador, por lo que se documentarán las decisiones y se contemplarán pruebas para los comportamientos importantes.

## **4\. Objetivos**

### **4.1. Objetivo general**

Ofrecer un catálogo público conectado a un panel de administración que permita mantener actualizada la disponibilidad de las prendas y centralizar las consultas en WhatsApp.

### **4.2. Objetivos específicos**

* Permitir que los clientes exploren prendas organizadas por categoría.  
* Mostrar información por variante de talle y color, incluyendo precio y disponibilidad.  
* Permitir que los clientes armen un carrito y envíen su consulta por WhatsApp.  
* Facilitar el registro de ingresos de mercadería, ventas y devoluciones.  
* Conservar un historial de los movimientos que modifican el stock.  
* Permitir que los clientes soliciten un aviso cuando vuelva una variante agotada.  
* Facilitar que el administrador contacte manualmente a las personas interesadas.  
* Desarrollar un proyecto que pueda presentarse y explicarse en un portfolio profesional.

## **5\. Usuarios**

### **5.1. Cliente**

Es la persona que visita el catálogo para consultar prendas.

Podrá explorar los productos, consultar sus variantes, agregar opciones disponibles al carrito y preparar un mensaje de WhatsApp. También podrá solicitar un aviso cuando una variante agotada vuelva a tener stock.

El cliente no necesitará crear una cuenta.

### **5.2. Administrador**

Es el dueño del emprendimiento y el único usuario del panel privado.

Será responsable de administrar el catálogo, mantener actualizado el stock, registrar las ventas y devoluciones, y contactar a los interesados en prendas repuestas.

## **6\. Alcance de la primera versión**

### **6.1. Catálogo público**

El catálogo permitirá:

* Mostrar prendas organizadas por categorías, como remeras, pantalones y buzos.  
* Filtrar productos por precio y talle.  
* Consultar las variantes de cada prenda según talle y color.  
* Mostrar fotos correspondientes a cada color.  
* Mantener un mismo precio para todas las variantes de una prenda en la primera versión.  
* Identificar las variantes agotadas y mostrar una prenda como «sin stock» cuando ninguna de sus variantes tenga unidades disponibles.  
* Mantener visibles las prendas agotadas.

Los talles de la primera versión serán **S, M, L, XL y XXL**.

### **6.2. Carrito y consulta por WhatsApp**

El cliente podrá agregar al carrito variantes que tengan stock disponible y preparar una consulta al WhatsApp del emprendimiento.

Antes de abrir WhatsApp, el sistema solicitará el nombre y número del cliente y comprobará nuevamente los precios y la disponibilidad. También limitará los intentos repetidos de generar consultas para reducir el uso abusivo.

El mensaje incluirá el detalle de las prendas, cantidades, precios y total estimado. El cliente deberá enviarlo desde WhatsApp.

El carrito no reservará ni descontará unidades. El stock se descontará cuando el administrador confirme la venta.

Los datos ingresados para preparar la consulta se usarán para generar el mensaje y no se guardarán como un historial de consultas en el sistema.

### **6.3. Administración del catálogo**

El administrador podrá:

* Crear y modificar prendas, categorías y variantes.  
* Administrar precios y fotos.  
* Guardar productos como borrador.  
* Publicar y despublicar prendas.

Las prendas despublicadas conservarán sus datos e historial, pero no aparecerán en el catálogo público.

### **6.4. Administración de stock**

El administrador podrá cargar el stock inicial de las variantes, registrar ingresos de mercadería y realizar ajustes manuales indicando un motivo.

El sistema conservará un historial de movimientos que permita consultar los cambios producidos por ingresos, ventas, devoluciones y ajustes.

La disponibilidad del catálogo dependerá de la información registrada. Por eso, el administrador deberá registrar también las ventas concretadas por Instagram, de forma presencial u otros canales.

### **6.5. Ventas y devoluciones**

El administrador podrá registrar ventas con una o varias variantes. Al confirmarlas, el sistema comprobará que exista stock suficiente y descontará las unidades correspondientes.

Las ventas conservarán los datos del comprador, el canal de venta y la información histórica de las prendas, cantidades y precios registrados.

El sistema permitirá registrar devoluciones parciales o totales. Las unidades registradas como devueltas volverán al stock disponible.

### **6.6. Avisos de reposición**

Un cliente interesado en una variante agotada podrá dejar su nombre y número de WhatsApp, y aceptar recibir un aviso cuando vuelva a haber stock.

El administrador podrá consultar las solicitudes pendientes incluso cuando la variante esté agotada. Cuando se reponga, podrá verlas ordenadas por fecha, abrir una conversación de WhatsApp con un mensaje preparado y, después de enviarlo, marcar manualmente la solicitud como avisada.

Los avisos no reservarán unidades. Si la variante vuelve a agotarse, las solicitudes pendientes permanecerán guardadas para una próxima reposición.

### **6.7. Acceso al panel**

El panel será privado y estará protegido mediante correo electrónico y contraseña. El administrador podrá cerrar sesión y recuperar su contraseña por correo.

La primera versión contará con una sola cuenta de administrador y no permitirá crear cuentas desde una pantalla pública.

## **7\. Reglas generales**

* El stock se controla por variante de producto, talle y color.  
* El stock no puede quedar negativo.  
* Una venta solo se confirma si hay unidades suficientes para todas las variantes incluidas.  
* El carrito y los avisos de reposición no reservan unidades.  
* Una devolución registrada no puede superar la cantidad vendida.  
* Los datos históricos de una venta no cambian cuando se modifica el catálogo.  
* Una persona no puede tener dos solicitudes de aviso pendientes para la misma variante.  
* Los envíos y retiros se acuerdan directamente por WhatsApp.

## **8\. Fuera del alcance de la primera versión**

* Pago online.  
* Cuentas y registro de clientes.  
* Reserva automática o manual de stock.  
* Envío automático de avisos por WhatsApp.  
* Gestión automatizada de envíos o retiros.  
* Acceso para múltiples administradores.  
* Registro de descuentos o precios especiales para una venta puntual.  
* Registro del dinero devuelto o de prendas devueltas que no vuelven al stock.  
* Historial de consultas generadas por los clientes.  
* Detección de consultas repetidas por producto o variante.

## **9\. Condiciones para que el sistema sea útil**

El catálogo mostrará la disponibilidad registrada en el sistema. Por eso, su precisión dependerá de que el administrador cargue oportunamente los ingresos de mercadería y registre las ventas realizadas por cualquier canal.

Como el carrito no reserva unidades, una variante que aparecía disponible podría agotarse antes de que se concrete la compra. La disponibilidad final se confirmará durante la conversación con el cliente.

## **10\. Decisiones técnicas iniciales**

Para el desarrollo se utilizarán:

* **Java y Spring Boot** para el backend.  
* **PostgreSQL** como base de datos.

