# **02 — Requisitos y reglas de negocio**

## **1\. Propósito del sistema**

El sistema permitirá administrar el catálogo y el stock de un emprendimiento de ropa, además de centralizar las consultas de los clientes en el WhatsApp del dueño.

Los clientes podrán explorar las prendas, consultar su disponibilidad por talle y color, armar un carrito y preparar una consulta por WhatsApp. El carrito no reservará ni descontará stock.

El dueño dispondrá de un panel privado desde el cual podrá administrar productos, registrar ingresos de mercadería, confirmar ventas, gestionar devoluciones y consultar movimientos de stock. También podrá contactar manualmente a las personas que hayan solicitado un aviso de reposición.

## **2\. Usuarios**

### **2.1. Cliente**

Es la persona que visita el catálogo público. No necesita crear una cuenta para consultar productos, armar un carrito, preparar una consulta por WhatsApp o solicitar un aviso de reposición.

### **2.2. Administrador**

Es el dueño del emprendimiento y el único usuario del panel privado. Se encarga de mantener actualizados los productos y el stock, registrar ventas y devoluciones, y contactar a las personas interesadas en variantes agotadas.

## **3\. Catálogo público**

### **RF-01. Visualización de productos**

El sistema deberá mostrar un catálogo público con las prendas publicadas por el administrador. Cada prenda podrá mostrar su nombre, descripción, fotos, precio y disponibilidad.

### **RF-02. Categorías**

Las prendas deberán organizarse en categorías, como remeras, pantalones o buzos.

Cada producto pertenecerá a **una sola categoría**. Una categoría podrá contener varios productos.

### **RF-03. Filtros**

El cliente podrá navegar por las categorías y filtrar las prendas por precio y talle. Al filtrar por talle, se mostrarán las prendas que tengan al menos una variante disponible en ese talle.

### **RF-04. Variantes**

Una prenda podrá tener distintas variantes. Cada variante corresponderá a una combinación de producto, talle y color, y tendrá su propio stock. Todas las variantes de una misma prenda tendrán el mismo precio.

### **RF-05. Talles**

En la primera versión, los talles disponibles serán:

**S, M, L, XL y XXL.**

### **RF-06. Precio de la prenda**

Todas las variantes de una misma prenda tendrán el mismo precio en la primera versión. La tarjeta y el detalle mostrarán ese precio.

### **RF-07. Fotos por color**

Cada color de una prenda podrá tener sus propias fotos. Un mismo color podrá contar con varias imágenes, compartidas por las variantes de ese producto y color.

### **RF-08. Disponibilidad de variantes**

El cliente podrá consultar la disponibilidad de cada combinación de talle y color. Las variantes sin unidades disponibles se mostrarán como **«sin stock»**.

### **RF-09. Prendas agotadas**

Las prendas publicadas seguirán apareciendo en el catálogo aunque estén agotadas.

Una prenda se mostrará como **«sin stock»** en el catálogo cuando ninguna de sus variantes tenga unidades disponibles.

Si al menos una variante tiene stock, la prenda no aparecerá como agotada en su totalidad, aunque se indicará cuáles de sus variantes no están disponibles.

## **4\. Carrito y consulta por WhatsApp**

### **RF-10. Agregar productos al carrito**

El cliente podrá agregar al carrito variantes que tengan stock disponible.

No se permitirá agregar una variante agotada ni seleccionar una cantidad superior al stock disponible en ese momento.

### **RF-11. Naturaleza del carrito**

El carrito servirá para preparar una consulta. Agregar una prenda al carrito no reservará ni descontará unidades.

El stock se descontará cuando el administrador registre y confirme una venta.

El carrito se mantendrá mientras el cliente navegue por la aplicación. Por ahora no se persistirá al cerrar la página.

### **RF-12. Datos del cliente**

Antes de abrir WhatsApp para preparar la consulta, el sistema solicitará al cliente su nombre y número de WhatsApp.

El sistema validará que el número tenga un formato válido. Esta validación no garantiza que el número exista ni que pertenezca a la persona que lo ingresó.

### **RF-13. Verificación previa de stock**

Antes de generar el mensaje, el sistema verificará nuevamente el stock de las variantes incluidas en el carrito.

Si alguna cantidad ya no está disponible, informará al cliente qué variante presenta el problema y le pedirá ajustar el carrito antes de continuar.

Esta comprobación no reserva las unidades. El stock podría volver a cambiar después de la verificación.

### **RF-14. Verificación previa de precios**

Antes de generar la consulta, el sistema verificará los precios vigentes.

Si el precio de alguna variante cambió desde que fue agregada al carrito, mostrará el precio actualizado y avisará al cliente para que lo revise antes de continuar.

### **RF-15. Mensaje de consulta**

Una vez verificadas las condiciones del carrito, el sistema abrirá WhatsApp con un mensaje preparado que incluirá:

* Nombre y número ingresados por el cliente.  
* Nombre de cada prenda.  
* Talle y color de cada variante.  
* Cantidad solicitada.  
* Precio unitario y subtotal de cada variante.  
* Total estimado de la consulta.  
* Aclaración de que la disponibilidad debe confirmarse.

El cliente deberá enviar el mensaje desde WhatsApp. Abrir la aplicación no confirma que el mensaje se haya enviado.

### **RF-16. Envío o retiro**

Los detalles de envío o retiro se acordarán directamente entre el cliente y el administrador por WhatsApp.

La primera versión no gestionará automáticamente estas opciones.

### **RF-17. Límite de intentos**

El sistema limitará los intentos repetidos de generar consultas desde una misma conexión durante un período determinado, para reducir el uso abusivo.

Los límites concretos y la forma de aplicarlos se definirán al especificar esta funcionalidad.

La primera versión no incluirá una comprobación de consultas repetidas por número y variante.

### **RF-18. Datos de las consultas**

El nombre y número ingresados para preparar la consulta se utilizarán para generar el mensaje de WhatsApp.

El sistema no los guardará como una consulta ni mantendrá un historial de consultas.

## **5\. Administración de productos**

### **RF-19. Creación y modificación**

El administrador podrá cargar y modificar prendas, categorías, variantes, precios y fotos.

Los datos generales de una prenda serán nombre, descripción y categoría, además de sus variantes y fotos por color.

### **RF-20. Borradores**

El administrador podrá guardar una prenda como borrador mientras completa sus datos.

Una prenda en borrador no se mostrará en el catálogo público.

### **RF-21. Publicación y despublicación**

Cuando una prenda esté lista, el administrador podrá publicarla.

También podrá despublicarla. Una prenda despublicada dejará de mostrarse al público, pero conservará sus datos y su historial en el panel.

### **RF-22. Precio del catálogo**

El administrador podrá modificar el precio de una prenda cuando lo necesite. El nuevo precio se aplicará a todas sus variantes y se mostrará en el catálogo.

## **6\. Administración de stock**

### **RF-23. Stock por variante**

El stock se controlará por variante, es decir, por cada combinación de prenda, talle y color.

El stock disponible de una variante no podrá quedar negativo.

### **RF-24. Carga inicial**

Al crear una prenda, el administrador podrá indicar la cantidad inicial disponible de cada variante.

### **RF-25. Ingreso de mercadería**

El administrador podrá registrar ingresos de mercadería para aumentar el stock de las variantes correspondientes.

### **RF-26. Ajustes manuales**

El administrador podrá corregir el stock cuando la cantidad registrada no coincida con la mercadería disponible.

Al realizar un ajuste, deberá indicar la cantidad correcta y el motivo. El sistema guardará la corrección en el historial.

### **RF-27. Historial de movimientos**

El administrador podrá consultar los movimientos que modificaron el stock. El historial incluirá cargas iniciales, ingresos de mercadería, ventas, devoluciones y ajustes manuales.

Cada movimiento mostrará:

* Variante afectada.  
* Fecha y hora.  
* Tipo de operación.  
* Cambio en la cantidad.  
* Stock resultante.  
* Motivo, cuando corresponda.

### **RF-28. Actualización del catálogo**

La disponibilidad mostrada en el catálogo deberá reflejar el stock registrado en el sistema.

Para que la información sea confiable, el administrador deberá registrar también las ventas realizadas por Instagram, de forma presencial o por cualquier otro canal.

## **7\. Registro de ventas**

### **RF-29. Contenido de una venta**

El administrador podrá registrar una venta que incluya una o varias prendas o variantes, indicando la cantidad de cada una.

### **RF-30. Datos del comprador**

Al registrar una venta, el administrador deberá ingresar el nombre y teléfono del comprador.

### **RF-31. Canal de venta**

El administrador registrará el canal por el que se concretó la venta. Las opciones iniciales serán:

* WhatsApp.  
* Instagram.  
* Presencial.  
* Otro.

### **RF-32. Confirmación y descuento de stock**

El stock se descontará cuando el administrador confirme la venta.

### **RF-33. Stock insuficiente**

El sistema no permitirá confirmar una venta si alguna variante no tiene stock suficiente.

En ese caso, informará cuál presenta el problema y no descontará stock de ninguna de las variantes incluidas en la venta.

### **RF-34. Información histórica**

El sistema conservará en cada ítem de venta:

* Nombre de la prenda al momento de la venta.  
* Talle y color vendidos.  
* Cantidad.  
* Precio unitario registrado.  
* Subtotal.

Estos datos históricos no cambiarán si posteriormente se modifica el catálogo.

El total de la venta será la suma de los subtotales de sus ítems.

### **RF-35. Descuentos y precio de venta**

El sistema registrará el precio vigente de la variante al momento de la venta.

La primera versión no incluirá una función para registrar descuentos ni modificar el precio de una venta puntual. Si el administrador acuerda otro importe con el comprador, esa diferencia no quedará reflejada en el sistema.

Por lo tanto, el total registrado podría diferir del importe efectivamente cobrado.

## **8\. Devoluciones**

### **Anulación de una venta cargada por error**

El administrador podrá anular una venta cargada por error y elegir cuántas unidades reponer al stock por cada variante. Para cada ítem, no podrá seleccionar más unidades que las vendidas menos las ya devueltas. Esta elección se realizará tanto si existen devoluciones registradas como si no; al anular, el stock aumentará en las cantidades seleccionadas.

La venta anulada seguirá visible, marcada como anulada, y no admitirá devoluciones ni una nueva anulación.

### **RF-36. Registro de devoluciones**

El administrador podrá buscar una venta y registrar la devolución de una o varias de sus prendas.

La devolución quedará asociada a la venta original.

### **RF-37. Devoluciones parciales y totales**

El sistema permitirá registrar devoluciones parciales y totales, así como varias devoluciones parciales sobre una misma venta.

La cantidad total devuelta de cada ítem, considerando todas sus devoluciones, no podrá superar la cantidad vendida.

### **RF-38. Motivo de devolución**

Al registrar una devolución, el administrador podrá indicar un motivo de manera opcional, de hasta 150 caracteres.

### **RF-39. Reposición por devolución**

Todas las unidades registradas como devueltas volverán al stock disponible y se reflejarán en el catálogo.

En esta primera versión, el administrador solo registrará mediante esta funcionalidad las prendas que puedan volver a venderse.

El control del dinero devuelto y el registro de prendas devueltas que no vuelven al stock quedan fuera del alcance de la primera versión.

## **9\. Avisos de reposición**

### **RF-40. Solicitud de aviso**

Cuando una variante esté agotada, el cliente podrá solicitar un aviso para cuando vuelva a estar disponible.

Para hacerlo, deberá ingresar su nombre y número de WhatsApp y aceptar recibir un aviso sobre esa variante.

### **RF-41. Datos de la solicitud**

Cada solicitud quedará asociada a una variante específica y guardará:

* Nombre del interesado.  
* Número de WhatsApp.  
* Prenda, talle y color.  
* Fecha y hora de la solicitud.  
* Estado: pendiente o avisada.

### **RF-42. Solicitudes duplicadas**

Si ya existe una solicitud pendiente para el mismo número de WhatsApp y la misma variante, el sistema no registrará otra y le informará al cliente que ya está anotado.

La forma de normalizar y validar los números se definirá al especificar esta funcionalidad.

### **RF-43. Visualización de interesados**

El administrador podrá consultar las solicitudes pendientes incluso si la variante está agotada. Cuando vuelva a tener stock, el panel mostrará las solicitudes correspondientes ordenadas desde la más antigua.

Si hay más personas interesadas que unidades disponibles, se mostrarán todas las solicitudes. El administrador decidirá a quién contactar.

### **RF-44. Envío manual**

El administrador podrá abrir una conversación de WhatsApp con un mensaje preparado para avisar que la variante volvió a estar disponible.

El envío será manual: el administrador deberá enviar el mensaje desde WhatsApp y luego marcar la solicitud como **«avisada»** en el panel.

Abrir la conversación no marcará automáticamente la solicitud como avisada.

### **RF-45. Solicitudes pendientes**

Si la variante vuelve a agotarse antes de contactar a todas las personas, las solicitudes pendientes permanecerán guardadas para una próxima reposición.

### **RF-46. Nueva solicitud**

Una persona cuya solicitud ya fue marcada como avisada podrá solicitar un nuevo aviso si la misma variante vuelve a agotarse.

### **RF-47. El aviso no reserva stock**

Solicitar o recibir un aviso no reserva unidades ni garantiza que la variante siga disponible cuando la persona responda.

## **10\. Acceso al panel**

### **RF-48. Inicio y cierre de sesión**

El administrador ingresará al panel con correo electrónico y contraseña, y podrá cerrar sesión.

La sesión se mantendrá mediante una cookie configurada de forma segura.

### **RF-49. Protección del panel**

El panel estará disponible únicamente para el administrador autenticado.

Quien intente acceder sin iniciar sesión será dirigido a la pantalla de acceso. Las operaciones privadas también deberán estar protegidas en el backend.

### **RF-50. Cuenta de administrador**

La primera versión tendrá una sola cuenta de administrador y no contará con una pantalla pública para crear cuentas de administrador.

Los clientes no necesitarán registrarse.

### **RF-51. Recuperación de contraseña**

El administrador podrá solicitar la recuperación de su contraseña ingresando el correo asociado a su cuenta.

El sistema enviará un enlace que permitirá establecer una contraseña nueva. El enlace tendrá una duración limitada y podrá utilizarse una sola vez.

## **11\. Reglas generales de negocio**

1. Cada producto pertenece a una sola categoría.  
2. Los talles disponibles son S, M, L, XL y XXL.  
3. Cada variante corresponde a una combinación de producto, talle y color.  
4. Todas las variantes de una prenda tienen el mismo precio; el stock se controla por variante.  
5. El stock de una variante no puede ser negativo.  
6. Una venta solo puede confirmarse si hay stock suficiente para todas sus variantes.  
7. El carrito y los avisos de reposición no reservan ni descuentan unidades.  
8. Una devolución no puede superar la cantidad vendida.  
9. Todas las unidades registradas como devueltas vuelven al stock.  
10. Los datos históricos de una venta no cambian cuando se modifica el catálogo.  
11. Una misma persona no puede tener dos avisos pendientes para la misma variante.  
12. La disponibilidad final y los detalles de envío o retiro se acuerdan por WhatsApp.

## **12\. Fuera del alcance de la primera versión**

* Pagos online.  
* Cuentas y registro de clientes.  
* Reserva automática o manual de stock.  
* Persistencia del carrito después de cerrar la página.  
* Gestión automatizada de envíos o retiros.  
* Envío automático de avisos por WhatsApp.  
* Acceso al panel para múltiples administradores.  
* Registro de descuentos o precios especiales para ventas puntuales.  
* Registro del dinero devuelto o de prendas devueltas que no vuelven al stock.  
* Historial de consultas generadas por los clientes.  
* Detección de consultas repetidas por producto o variante.

## **13\. Requisitos no funcionales**

### **13.1. Seguridad y protección de datos**

#### **RNF-01. Acceso protegido**

Solo el administrador autenticado podrá acceder al panel y ejecutar sus operaciones.

El servidor deberá verificar la autorización de cada operación protegida, independientemente de los controles mostrados en la interfaz.

#### **RNF-02. Protección de contraseñas y credenciales**

La contraseña del administrador no deberá almacenarse como texto legible. Se utilizará un mecanismo seguro de hash de contraseñas.

Las contraseñas, claves de acceso y demás credenciales sensibles no deberán publicarse en el repositorio.

#### **RNF-03. Comunicación segura**

Cuando el sistema esté publicado, toda comunicación entre el navegador y la aplicación deberá utilizar HTTPS, tanto en el catálogo público como en el panel de administración.

#### **RNF-04. Límite de intentos**

El sistema deberá limitar los intentos repetidos en operaciones sensibles, como el inicio de sesión, la solicitud de recuperación de contraseña y la generación de consultas por WhatsApp.

Los límites específicos se definirán al detallar cada funcionalidad.

#### **RNF-05. Recuperación segura de contraseña**

Los enlaces de recuperación de contraseña deberán tener una duración limitada y dejar de ser válidos una vez utilizados.

La respuesta pública del sistema no deberá revelar si el correo ingresado corresponde o no a una cuenta registrada.

#### **RNF-06. Protección de datos de clientes**

Los nombres y números de WhatsApp de las personas que soliciten avisos de reposición deberán estar disponibles únicamente para el administrador y utilizarse para gestionar dichos avisos.

Los datos ingresados para preparar una consulta por WhatsApp se usarán para generar el mensaje. El sistema no los guardará como una consulta ni mantendrá un historial de consultas.

#### **RNF-07. Registro de eventos sensibles**

El sistema deberá registrar eventos relevantes para investigar problemas, como intentos fallidos de acceso y errores en operaciones de stock.

Los registros no deberán incluir contraseñas ni enlaces de recuperación. El nivel de detalle y el tiempo de conservación se definirán más adelante.

### **13.2. Consistencia y respaldo de datos**

#### **RNF-08. Consistencia del stock**

Al confirmar una venta, el registro de la operación y el descuento de todas sus variantes deberán completarse juntos.

Si la operación falla, no deberá quedar una venta parcialmente registrada ni descontarse solo una parte del stock.

La misma regla se aplicará a las devoluciones: su registro y la reposición de las unidades deberán completarse juntos.

#### **RNF-09. Operaciones simultáneas**

El sistema deberá evitar que operaciones simultáneas produzcan descuentos superiores al stock disponible.

Por ejemplo, si queda una unidad de una variante, no deberán poder confirmarse dos ventas simultáneas de una unidad cada una.

#### **RNF-10. Copias de seguridad**

El sistema deberá contar con copias de seguridad de la información importante, incluidos productos, stock, ventas, devoluciones y solicitudes de aviso.

También deberá existir un procedimiento para restaurar los datos. Las imágenes deberán contemplarse en la estrategia de respaldo.

La frecuencia y ubicación de las copias se definirán cuando se elija el servicio de alojamiento.

#### **RNF-11. Conservación de datos ante errores**

Si una operación falla, el sistema deberá informarlo y evitar que la información quede modificada parcialmente.

Los datos guardados previamente no deberán perderse como consecuencia de la operación fallida.

### **13.3. Facilidad de uso, dispositivos y rendimiento**

#### **RNF-12. Adaptación a dispositivos**

El catálogo y el panel deberán adaptarse a pantallas de distintos tamaños, especialmente celulares y computadoras.

#### **RNF-13. Facilidad de uso del panel**

El administrador deberá poder realizar las tareas habituales, como cargar mercadería, registrar ventas y consultar avisos pendientes, sin conocimientos de programación.

Los formularios deberán utilizar nombres claros y mostrar mensajes que ayuden a corregir errores.

#### **RNF-14. Información clara sobre disponibilidad**

El cliente deberá poder distinguir las variantes disponibles de las agotadas, identificar el precio de la variante seleccionada y comprender que agregar un producto al carrito no reserva stock.

El sistema no deberá depender únicamente del color para indicar la disponibilidad.

#### **RNF-15. Rendimiento del catálogo**

El catálogo deberá permitir una navegación fluida. Las imágenes deberán prepararse para mantener una calidad adecuada sin dificultar innecesariamente la carga.

Los tiempos de respuesta específicos se definirán cuando se conozcan el alojamiento y el volumen aproximado de productos e imágenes.

#### **RNF-16. Compatibilidad con navegadores**

El sistema deberá funcionar en versiones recientes de los navegadores más utilizados en celulares y computadoras.

Los navegadores concretos que se probarán se definirán más adelante.

#### **RNF-17. Accesibilidad básica**

La interfaz deberá ser legible, permitir la navegación mediante teclado e identificar de forma clara los campos de los formularios y sus mensajes de error.

### **13.4. Disponibilidad y mantenimiento**

#### **RNF-18. Disponibilidad del catálogo**

El catálogo deberá poder consultarse fuera del horario de atención del emprendimiento.

El objetivo de disponibilidad y sus posibles garantías se definirán al seleccionar el servicio de alojamiento.

#### **RNF-19. Dependencia de WhatsApp**

El catálogo deberá poder consultarse aunque WhatsApp no esté disponible.

Si el cliente no logra completar la comunicación por WhatsApp, el stock no deberá modificarse ni deberá registrarse una venta por ese motivo.

#### **RNF-20. Mantenimiento y documentación**

El proyecto deberá estar organizado y documentado para facilitar cambios y correcciones.

El repositorio deberá incluir instrucciones para instalar, configurar y ejecutar el sistema, así como para ejecutar sus pruebas.

#### **RNF-21. Pruebas de comportamientos importantes**

El sistema deberá contar con pruebas para las reglas principales, en particular:

* Confirmación de ventas y descuento de stock.  
* Rechazo de ventas con stock insuficiente.  
* Operaciones simultáneas que compiten por el mismo stock.  
* Devoluciones y reposición de unidades.  
* Prevención de solicitudes de aviso duplicadas.  
* Protección del acceso al panel.  
* Conservación de los datos históricos de una venta.

Los casos concretos se detallarán al especificar cada funcionalidad.

#### **RNF-22. Configuración por entorno**

Los datos de configuración que cambien entre desarrollo y producción, como la conexión a la base de datos y las credenciales de servicios externos, deberán poder configurarse sin modificar el código fuente.

Las credenciales no deberán publicarse en el repositorio.

