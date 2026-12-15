# **04 — Arquitectura del sistema**

## **1\. Propósito**

Este documento describe la arquitectura general del sistema para el emprendimiento de ropa: sus componentes, responsabilidades, formas de comunicación y estrategia inicial de despliegue.

Las decisiones técnicas se basan en la visión, los requisitos y el modelo de dominio definidos para la primera versión. Las decisiones que todavía necesitan evaluación se identifican como pendientes.

## **2\. Objetivos de la arquitectura**

La arquitectura deberá permitir:

* Desarrollar un catálogo público y un panel privado de administración.  
* Mantener organizadas las funcionalidades según las áreas del negocio.  
* Aplicar las reglas de stock y ventas de manera consistente.  
* Proteger las operaciones y los datos del administrador.  
* Integrar almacenamiento externo de imágenes y envío de correos.  
* Facilitar las pruebas, el mantenimiento y la evolución del proyecto.  
* Desplegar una versión de prueba y evaluar una opción económica para el uso real.

## **3\. Tecnologías principales**

| Componente | Tecnología | Responsabilidad |
| ----- | ----- | ----- |
| Frontend | React | Mostrar el catálogo, el carrito y el panel privado. |
| Backend | Java y Spring Boot | Exponer la API, aplicar las reglas de negocio y proteger las operaciones. |
| Base de datos | PostgreSQL | Almacenar los datos del sistema. |
| Almacenamiento de imágenes | Cloudflare R2 | Guardar las fotos de los productos en producción. |
| Correo | Proveedor pendiente | Enviar mensajes de recuperación de contraseña. |
| Comunicación con clientes | WhatsApp | Permitir consultas y avisos enviados manualmente. |

Versiones y bibliotecas elegidas al preparar el proyecto:

* **Backend:** Java 21, Spring Boot 3.5 (web, seguridad, JPA, validación y correo), Flyway para las migraciones y Maven.  
* **Frontend:** React 19 con Vite, React Router para la navegación y `fetch` para las solicitudes. Los estilos son CSS propio con variables, sin bibliotecas de componentes. Las páginas públicas tienen la identidad de la tienda (negros con detalles en blanco, Bricolage Grotesque e Instrument Sans, servidas desde la propia app con los paquetes `@fontsource-variable`); el panel conserva su estilo propio.  
* **Pruebas:** JUnit, MockMvc y Testcontainers (PostgreSQL real en Docker) en el backend; Vitest y Testing Library en el frontend.  
* **Desarrollo local:** Docker Compose con PostgreSQL y Mailpit, un servidor de correo de prueba.

## **4\. Vista general**

flowchart TD

    U\["Cliente o administrador"\] \--\> R\["Frontend React"\]

    R \--\>\|API REST\| S\["Backend Spring Boot"\]

    S \--\> P\["PostgreSQL"\]

    S \--\> F\["Cloudflare R2"\]

    S \--\> E\["Servicio de correo"\]

    R \--\> W\["WhatsApp"\]

El frontend y el backend se comunicarán mediante HTTP y utilizarán JSON para el intercambio de datos de la API.

React mostrará las imágenes a partir de las direcciones recibidas desde el backend. En producción, las fotos públicas se servirán desde la ubicación configurada para R2; en desarrollo, desde el propio backend (sección 11).

## **5\. Estilo arquitectónico**

El backend se desarrollará como un **monolito organizado por funcionalidades**.

Esto significa que:

* Habrá una sola aplicación Spring Boot.  
* Las áreas del negocio se organizarán en módulos internos.  
* Los módulos compartirán el despliegue y la base de datos.  
* Cada módulo tendrá responsabilidades definidas.  
* No se utilizarán microservicios en la primera versión.

La organización modular deberá facilitar que una funcionalidad pueda entenderse y modificarse sin repartir todo su código entre carpetas generales de controladores, servicios y repositorios.

## **6\. Estructura general del proyecto**

La estructura del repositorio es:

```
catalogoRopa/
├── docs/
│   ├── 01 - Visión y alcance del proyecto.md
│   ├── 02 - Requisitos y reglas de negocio.md
│   ├── 03 - Dominio.md
│   ├── 04 - Arquitectura.md
│   ├── 05 - Plan de desarrollo.md
│   └── adr/
├── specs/
├── backend/
├── frontend/
└── compose.yaml
```

* **`docs/`:** documentación general y decisiones del proyecto. Las decisiones de arquitectura aprobadas se registran en `docs/adr/`.  
* **`specs/`:** especificaciones y planes de implementación de cada funcionalidad.  
* **`backend/`:** aplicación Spring Boot.  
* **`frontend/`:** aplicación React.  
* **`compose.yaml`:** servicios para el desarrollo local (PostgreSQL y Mailpit).

## **7\. Backend**

### **7.1. Organización por funcionalidades**

La estructura del backend es:

```
backend/
└── src/main/java/com/catalogoropa/
    ├── catalogo/      (implementado)
    ├── inventario/    (implementado)
    ├── seguridad/     (implementado)
    ├── comun/         errores comunes de la API, límite de intentos y teléfono
    ├── ventas/        (implementado)
    ├── mensajes/      (implementado) textos editables de WhatsApp
    └── avisos/        (pendiente)
```

Cada módulo agrupará el código relacionado con su funcionalidad. Dentro de cada uno se separarán las responsabilidades que hagan falta, como exposición HTTP, operaciones de aplicación y persistencia.

No será obligatorio crear todas las carpetas internas desde el comienzo: se agregarán cuando exista código que las necesite.

### **7.2. Módulos**

| Módulo | Responsabilidades |
| ----- | ----- |
| **Catálogo** | Administrar productos, categorías, variantes, precios, fotos y publicación. Proporcionar información para el catálogo público. |
| **Inventario** | Administrar stock disponible, ingresos de mercadería, ajustes y movimientos. |
| **Ventas** | Registrar y confirmar ventas, conservar sus datos históricos, gestionar devoluciones y anular ventas cargadas por error. |
| **Avisos** | Gestionar solicitudes de reposición, sus estados y la consulta de interesados. |
| **Mensajes** | Guardar y validar los textos editables de los mensajes de WhatsApp y completarlos con los datos de cada caso. |
| **Seguridad** | Autenticar al administrador y gestionar la recuperación de contraseña. |

### **7.3. Comunicación entre módulos**

Los módulos colaborarán mediante operaciones definidas en el propio backend.

Por ejemplo, al confirmar una venta, el módulo de ventas necesitará comprobar y descontar unidades mediante las capacidades del módulo de inventario.

No habrá llamadas HTTP entre módulos de la misma aplicación. Cada módulo expone sus operaciones como clases de Spring que los demás usan directamente. Por ejemplo, todos los cambios de stock pasan por `OperacionesDeStock` (inventario), que el catálogo usa al crear una variante con stock inicial y las ventas al confirmar, devolver o anular. Las operaciones que usan las ventas exigen una transacción abierta (`Propagation.MANDATORY`): así el registro de la venta y sus cambios de stock se confirman o se deshacen juntos.

### **7.4. API REST**

Spring Boot expondrá una API REST para que React pueda:

* Consultar el catálogo público.  
* Comprobar precios y disponibilidad del carrito.  
* Registrar solicitudes de aviso.  
* Autenticar al administrador.  
* Ejecutar las operaciones privadas del panel.

La API recibirá y devolverá datos en JSON cuando corresponda. Las fotos se envían como `multipart/form-data`.

Las operaciones del panel están bajo `/api/admin/` y requieren la sesión del administrador. El catálogo público está bajo `/api/catalogo/` y no requiere sesión; su única operación que modifica algo del lado del servidor, la consulta del carrito (`POST /api/catalogo/consultas`), igual exige el token CSRF. Las rutas, formatos y códigos de error de cada funcionalidad se detallan en su plan técnico, en `specs/`.

Los errores se responden en formato **ProblemDetail** (RFC 9457), con mensajes en español que el frontend puede mostrar:

* `detail`: el mensaje general.  
* `campos`: el mensaje de cada campo inválido, en los errores de validación (`400`).  
* `errores`: una lista de problemas, cuando hay varios (por ejemplo, los requisitos que le faltan a una prenda para publicarse, `422`).  
* `problemas`: los cambios que encontró la consulta del carrito en cada variante (no disponible, sin stock suficiente o precio cambiado), en el `409`.

## **8\. Frontend**

### **8.1. Aplicación React**

El frontend será una aplicación React con dos áreas:

* **Área pública:** catálogo, detalle de productos, carrito y solicitud de avisos.  
* **Área privada:** inicio de sesión, recuperación de contraseña y panel de administración.

Las secciones privadas tendrán una navegación diferenciada y estarán disponibles para el administrador autenticado.

### **8.2. Organización por funcionalidades**

La estructura actual es:

```
frontend/
└── src/
    ├── app/
    ├── funcionalidades/
    │   ├── acceso/
    │   ├── catalogo/
    │   ├── carrito/
    │   ├── categorias/
    │   ├── productos/
    │   ├── inventario/
    │   └── ventas/
    ├── panel/
    ├── publico/
    ├── servicios/
    └── pruebas/
```

* **`app/`:** inicio de la aplicación y navegación.  
* **`funcionalidades/`:** pantallas y lógica agrupadas por área. Se sumará `avisos/` en la próxima etapa.  
* **`panel/`:** diseño común del panel privado (encabezado, menú y cierre de sesión).  
* **`publico/`:** diseño común de las páginas públicas (nombre de la tienda y enlace al carrito).  
* **`servicios/`:** comunicación con la API (`api.js`: JSON o archivos, token CSRF y conversión de los errores).  
* **`pruebas/`:** configuración de Vitest.

Todavía no hay una carpeta de componentes compartidos: se creará cuando un componente se reutilice entre funcionalidades.

### **8.3. Pantallas principales**

**Área pública:**

* Catálogo y categorías.  
* Detalle de producto.  
* Carrito.  
* Solicitud de aviso de reposición.

**Área privada:**

* Inicio de sesión.  
* Recuperación de contraseña.  
* Administración de productos y categorías.  
* Administración de stock y consulta de movimientos.  
* Registro y consulta de ventas.  
* Registro de devoluciones.  
* Gestión de avisos de reposición.

Estas secciones no determinan todavía el diseño visual definitivo.

### **8.4. Carrito**

React mantiene el carrito en un contexto (`CarritoContext`) y lo guarda en `sessionStorage`: se conserva al navegar y al recargar la página, pero no al cerrar la pestaña o el navegador. Guarda lo necesario para mostrarse sin consultar al servidor, incluido el precio que vio el cliente, y admite hasta 10 unidades por variante.

El carrito no reserva ni descuenta stock. Al pedir la consulta, el backend verifica disponibilidad, stock y precios; si algo cambió, React marca cada ítem afectado y actualiza los precios para que el cliente los revise antes de volver a consultar.

## **9\. Persistencia y consistencia**

### **9.1. Base de datos**

PostgreSQL almacenará la información persistente necesaria, incluyendo:

* Productos, categorías, variantes y referencias a imágenes.  
* Stock y movimientos.  
* Ventas, ítems y datos históricos.  
* Devoluciones.  
* Solicitudes de aviso.  
* Datos necesarios para el acceso del administrador.

El esquema se crea y versiona con migraciones de **Flyway** (`backend/src/main/resources/db/migration`), y JPA se usa para acceder a los datos (ADR 0002). Una migración ya aplicada no se modifica: cada cambio se agrega como una migración nueva.

### **9.2. Transacciones**

La confirmación de una venta deberá registrar la operación y descontar el stock de todas sus variantes como una sola transacción.

Si hay stock insuficiente o falla una parte de la operación, no deberá confirmarse la venta ni descontarse ninguna unidad.

El registro de una devolución y la reposición de sus unidades también deberán completarse de manera conjunta, igual que la anulación de una venta y la reposición de las unidades elegidas.

### **9.3. Operaciones simultáneas**

El backend y la base de datos deberán impedir que operaciones simultáneas de venta descuenten más unidades de las disponibles.

Cada operación de stock bloquea la fila de la variante (`SELECT ... FOR UPDATE`) hasta terminar su transacción, y la base rechaza un stock negativo como última protección (ADR 0003). Las operaciones que afectan varias variantes, como una venta con varios ítems, las bloquean en orden ascendente de identificador para evitar bloqueos mutuos.

Las devoluciones y anulaciones bloquean además la fila de la venta antes de leer lo ya devuelto, para que dos operaciones sobre la misma venta (por ejemplo, un doble envío desde el panel) no repongan más unidades de las vendidas (ADR 0005). Las pruebas de `ConcurrenciaVentaTest` lanzan estas operaciones en simultáneo y fallan si se quitan los bloqueos.

Con el mismo mecanismo, las operaciones que pueden cambiar si una prenda cumple los requisitos de publicación bloquean la fila de la prenda, para que una publicación no se cruce con, por ejemplo, la eliminación de su última foto.

### **9.4. Historial**

Los datos históricos de una venta, incluidos nombre de producto, talle, color y precio unitario, deberán conservarse aunque posteriormente cambien los datos del catálogo. Cada ítem de venta guarda una copia de esos datos; la referencia a la variante solo se usa para reponer stock.

Los movimientos generados por ventas, devoluciones y anulaciones identifican la operación en su motivo (por ejemplo, «Venta n.º 12»), sin una clave foránea de `movimiento_stock` hacia las ventas, para no acoplar el inventario al módulo de ventas.

Los movimientos de stock deberán permitir identificar cómo y cuándo cambió la cantidad disponible.

## **10\. Seguridad y autenticación**

### **10.1. Acceso al panel**

El administrador ingresará con correo y contraseña. El backend creará una sesión y el navegador utilizará una cookie para identificarla en las solicitudes posteriores.

Al cerrar sesión, el backend invalidará la sesión.

### **10.2. Cookies y protección CSRF**

La cookie de sesión se configurará con:

* `HttpOnly`, para impedir su lectura desde JavaScript.  
* `Secure` en producción, para enviarla únicamente mediante HTTPS.  
* Una política `SameSite` apropiada para el despliegue.

Las operaciones que modifican datos tienen protección contra **CSRF**: el backend entrega el token en la cookie legible `XSRF-TOKEN` y React lo devuelve en el header `X-XSRF-TOKEN` (ADR 0001).

La cookie de sesión y el mecanismo empleado para comunicar el token CSRF cumplen funciones distintas.

### **10.3. Autorización**

Las operaciones privadas deberán validarse en el backend. Ocultar una pantalla o botón en React no será suficiente para proteger la API.

No habrá registro público de administradores en la primera versión.

### **10.4. Contraseñas y credenciales**

Las contraseñas se almacenarán mediante un mecanismo seguro de hash. Las credenciales de base de datos y servicios externos se configurarán por entorno y no se publicarán en el repositorio.

### **10.5. Límite de intentos**

El backend aplicará límites a operaciones sensibles, como inicio de sesión, recuperación de contraseña y generación de consultas por WhatsApp.

Se usa un contador propio en memoria (`LimitadorDeIntentos`, en `comun`), válido mientras haya una sola instancia del backend. Los valores del inicio de sesión y la recuperación están en `specs/acceso-panel/spec.md`; las consultas por WhatsApp admiten 10 intentos cada 15 minutos por dirección IP, contando también los rechazados por stock o precio (`specs/catalogo-y-carrito/spec.md`). Al superar un límite, la API responde `429` con el header `Retry-After`.

Los límites por IP usan `request.getRemoteAddr()`. Detrás del proxy de la plataforma de despliegue, esa dirección sería la del proxy y todos los clientes compartirían el mismo límite. Por eso, al desplegar se configura `FORWARD_HEADERS_STRATEGY=native`: Tomcat toma la IP del cliente del header `X-Forwarded-For`, pero solo si el pedido llega desde una dirección interna (`server.tomcat.remoteip.internal-proxies`, que por defecto incluye las redes privadas y 127.0.0.1). Así un cliente no puede inventar su IP con ese header para evitar los límites. Se descartó la opción `framework` de Spring, que acepta el header venga de donde venga. Si el proxy de la plataforma no usa una dirección privada, hay que indicar la suya en `SERVER_TOMCAT_REMOTEIP_INTERNAL_PROXIES`. En desarrollo no hay proxy y la opción queda desactivada. `IpDetrasDeProxyIntegracionTest` e `IpConProxyNoConfiableIntegracionTest` prueban ambos casos con un servidor real.

## **11\. Imágenes**

### **11.1. Producción**

Las fotos de los productos se almacenarán en **Cloudflare R2**.

El administrador las cargará desde el panel. Spring Boot gestionará la carga y PostgreSQL conservará las referencias necesarias para asociarlas al producto y color correspondientes.

Las imágenes del catálogo serán públicas. Las operaciones de carga y administración estarán protegidas.

### **11.2. Desarrollo local**

En desarrollo, las fotos se guardan en una carpeta local (`backend/imagenes`, configurable con `APP_IMAGENES_DIRECTORIO`) y el backend las publica en `/imagenes/`.

El almacenamiento se usa a través de la interfaz `AlmacenamientoImagenes`, así que para R2 alcanza con agregar otra implementación y cambiar la dirección base de las imágenes (`app.imagenes.url-base`). La decisión está registrada en el ADR 0004.

### **11.3. Validación y errores**

El backend acepta JPEG, PNG y WebP de hasta 5 MB. El tipo se comprueba por los primeros bytes del archivo, no por la extensión. El archivo se guarda con un nombre aleatorio generado por el sistema, nunca con el que envía el usuario.

El archivo y su referencia en PostgreSQL están en sistemas diferentes, así que el orden evita referencias sin archivo: al cargar, primero se guarda el archivo y después la referencia (si la referencia falla, se borra el archivo); al eliminar, primero se borra la referencia y después el archivo. Si un archivo no se puede borrar, queda sin uso y se registra en los logs.

Las copias de seguridad deberán contemplar también las imágenes, además de la base de datos.

## **12\. Correo de recuperación**

El backend envía los enlaces de recuperación de contraseña por SMTP. En desarrollo usa Mailpit, que muestra los correos sin enviarlos a internet. El proveedor de producción queda pendiente.

El enlace tendrá una duración limitada y podrá utilizarse una sola vez.

Si falla el envío, el administrador conservará su contraseña actual. La respuesta pública no deberá revelar si el correo ingresado corresponde a una cuenta existente.

## **13\. Integración con WhatsApp**

La primera versión utilizará WhatsApp para:

* Que el cliente envíe manualmente la consulta preparada desde el carrito.  
* Que el administrador envíe manualmente avisos de reposición.

No se integrará una API de envío automático de mensajes.

El sistema no podrá confirmar que el usuario haya enviado un mensaje únicamente porque se abrió WhatsApp. Por eso, el administrador marcará los avisos como enviados manualmente.

Los datos ingresados para preparar una consulta se utilizarán para generar el mensaje y no se conservarán como un historial de consultas.

El backend arma el mensaje con los datos ya verificados y devuelve un enlace `https://wa.me/<número>?text=<mensaje>`, que React abre en la misma pestaña (en los celulares, abrir una ventana nueva después de esperar al servidor suele bloquearse). El número del negocio se configura con `APP_WHATSAPP_NUMERO` (solo dígitos, con el código de país). Si no está configurado, el catálogo funciona y la consulta responde `503`; si tiene un formato inválido, el backend no arranca.

El texto del mensaje de consulta es una plantilla que el administrador edita desde el panel, con marcadores como `{productos}` y `{total}` (módulo `mensajes`, `specs/mensajes-editables/`). Solo se guarda en la base cuando se modifica; el texto original está en el código (`TipoMensaje`) y restaurarlo es borrar la fila. Los marcadores se reemplazan en una sola pasada, para que un dato ingresado por el cliente que parezca un marcador no se interprete.

El teléfono del cliente se acepta en formato argentino y se normaliza como `+549` seguido de 10 dígitos (clase `Telefono`, en `comun`; las reglas están en la especificación del catálogo). Las ventas usan la misma validación para el teléfono del comprador.

## **14\. Manejo de errores**

El frontend deberá mostrar mensajes comprensibles cuando una operación no pueda completarse.

Entre los casos que se deberán contemplar:

| Situación | Comportamiento esperado |
| ----- | ----- |
| Stock insuficiente al confirmar una venta. | Se informan todas las prendas con problemas (`409` con `errores`) y no se registra ni descuenta ninguna parte de la venta. |
| Devolución o anulación que supera las unidades vendidas. | Se informan las prendas con problemas (`409` con `errores`) y no se registra la operación ni cambia el stock. |
| Cambio de precio o stock en el carrito. | Se informa al cliente y se le permite revisar o ajustar el carrito antes de continuar. |
| Falla en la carga de una imagen. | Se informa el error y no se presenta la foto como cargada correctamente. |
| Falla en el envío del correo de recuperación. | Se mantiene la contraseña actual y se ofrece una indicación general para volver a intentar, sin revelar si existe la cuenta. |
| WhatsApp no está disponible. | El catálogo podrá seguir consultándose; no se registra una venta ni cambia el stock. |
| La base de datos no está disponible. | Las operaciones que dependen de ella no podrán completarse y se informará el error sin confirmar cambios parciales. |

Los errores de la API usan el formato ProblemDetail descrito en la sección 7.4.

## **15\. Despliegue por etapas**

### **15.1. Desarrollo local**

Durante el desarrollo se podrán ejecutar React, Spring Boot y PostgreSQL en la computadora del desarrollador.

Se podrá utilizar almacenamiento local de imágenes para no depender de R2 en todas las pruebas.

### **15.2. Demo y pruebas**

La propuesta inicial para una versión accesible por internet es:

* React y Spring Boot en Render gratuito.  
* PostgreSQL en Neon gratuito.  
* Imágenes en Cloudflare R2.

Esta etapa servirá para pruebas y para mostrar una demo. Se deberán considerar las pausas por inactividad y los límites de los planes gratuitos.

### **15.3. Uso real**

Antes de que el emprendimiento dependa del sistema se revisarán:

* Disponibilidad y tiempos de respuesta.  
* Costos y límites de los servicios.  
* Seguridad y configuración del acceso.  
* Copias de seguridad y pruebas de restauración.  
* Servicio de correo.  
* Dominio, si se decide utilizar uno propio.

Se evaluará Railway Hobby como opción inicial para alojar la aplicación y PostgreSQL. La elección definitiva dependerá de las condiciones y costos vigentes al momento de publicar.

### **15.4. Origen del frontend y la API**

Se buscará publicar React y la API bajo un mismo origen, por ejemplo:

```
https://mitienda.com/       → React
https://mitienda.com/api/   → Spring Boot
```

La configuración concreta del servidor o proxy dependerá de la plataforma elegida. Deberá ser compatible con las cookies de sesión y la protección CSRF.

## **16\. Pruebas**

El proyecto deberá contar con pruebas para las reglas más importantes, incluyendo:

* Confirmación de ventas con stock suficiente.  
* Rechazo completo de ventas con stock insuficiente.  
* Operaciones simultáneas que compiten por el mismo stock.  
* Devoluciones parciales y totales.  
* Solicitudes de aviso duplicadas.  
* Protección de las operaciones privadas.  
* Conservación de los datos históricos de una venta.

La estrategia y las herramientas concretas se detallarán al preparar el proyecto y especificar cada funcionalidad.

## **17\. Decisiones pendientes**

* Proveedor de correo de producción.  
* Implementación del almacenamiento de imágenes en R2.  
* Frecuencia y ubicación de los respaldos (base de datos e imágenes), y procedimiento de restauración.  
* Configuración del proxy, las cookies y CSRF en los entornos publicados.  
* Proveedor definitivo de producción.

## **18\. Relación con las especificaciones**

Antes de implementar una funcionalidad, se redactará su especificación en `specs/`. Allí se detallarán su comportamiento, reglas, criterios de aceptación y casos de error.

La arquitectura podrá ajustarse si una especificación o la implementación revela una necesidad nueva. Las decisiones modificadas deberán quedar reflejadas en la documentación.

