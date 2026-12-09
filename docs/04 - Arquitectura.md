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

Las versiones concretas de Java, Spring Boot, React y las bibliotecas complementarias se definirán al preparar el proyecto.

## **4\. Vista general**

flowchart TD

    U\["Cliente o administrador"\] \--\> R\["Frontend React"\]

    R \--\>\|API REST\| S\["Backend Spring Boot"\]

    S \--\> P\["PostgreSQL"\]

    S \--\> F\["Cloudflare R2"\]

    S \--\> E\["Servicio de correo"\]

    R \--\> W\["WhatsApp"\]

El frontend y el backend se comunicarán mediante HTTP y utilizarán JSON para el intercambio de datos de la API.

React mostrará las imágenes a partir de las referencias recibidas desde el backend. Las fotos públicas se servirán desde la ubicación configurada para R2.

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

La estructura inicial propuesta es:

```
emprendimiento-ropa/
├── docs/
│   ├── 01-vision.md
│   ├── 02-requisitos-y-reglas-de-negocio.md
│   ├── 03-dominio.md
│   └── 04-arquitectura.md
├── specs/
├── backend/
└── frontend/
```

* **`docs/`:** documentación general y decisiones del proyecto.  
* **`specs/`:** especificaciones y planes de implementación de cada funcionalidad.  
* **`backend/`:** aplicación Spring Boot.  
* **`frontend/`:** aplicación React.

Esta estructura podrá ajustarse durante la preparación del repositorio si aparece una necesidad concreta.

## **7\. Backend**

### **7.1. Organización por funcionalidades**

La estructura inicial del backend será similar a:

```
backend/
└── src/main/java/com/emprendimiento/
    ├── catalogo/
    ├── inventario/
    ├── ventas/
    ├── avisos/
    └── seguridad/
```

Cada módulo agrupará el código relacionado con su funcionalidad. Dentro de cada uno se separarán las responsabilidades que hagan falta, como exposición HTTP, operaciones de aplicación y persistencia.

No será obligatorio crear todas las carpetas internas desde el comienzo: se agregarán cuando exista código que las necesite.

### **7.2. Módulos**

| Módulo | Responsabilidades |
| ----- | ----- |
| **Catálogo** | Administrar productos, categorías, variantes, precios, fotos y publicación. Proporcionar información para el catálogo público. |
| **Inventario** | Administrar stock disponible, ingresos de mercadería, ajustes y movimientos. |
| **Ventas** | Registrar y confirmar ventas, conservar sus datos históricos y gestionar devoluciones. |
| **Avisos** | Gestionar solicitudes de reposición, sus estados y la consulta de interesados. |
| **Seguridad** | Autenticar al administrador y gestionar la recuperación de contraseña. |

### **7.3. Comunicación entre módulos**

Los módulos colaborarán mediante operaciones definidas en el propio backend.

Por ejemplo, al confirmar una venta, el módulo de ventas necesitará comprobar y descontar unidades mediante las capacidades del módulo de inventario.

No habrá llamadas HTTP entre módulos de la misma aplicación. La forma concreta de exponer sus operaciones internas se definirá durante la implementación.

### **7.4. API REST**

Spring Boot expondrá una API REST para que React pueda:

* Consultar el catálogo público.  
* Comprobar precios y disponibilidad del carrito.  
* Registrar solicitudes de aviso.  
* Autenticar al administrador.  
* Ejecutar las operaciones privadas del panel.

La API recibirá y devolverá datos en JSON cuando corresponda.

Las rutas, formatos de petición y respuesta, códigos de error y demás detalles se definirán antes de implementar cada funcionalidad.

## **8\. Frontend**

### **8.1. Aplicación React**

El frontend será una aplicación React con dos áreas:

* **Área pública:** catálogo, detalle de productos, carrito y solicitud de avisos.  
* **Área privada:** inicio de sesión, recuperación de contraseña y panel de administración.

Las secciones privadas tendrán una navegación diferenciada y estarán disponibles para el administrador autenticado.

### **8.2. Organización por funcionalidades**

La estructura inicial propuesta es:

```
frontend/
└── src/
    ├── app/
    ├── funcionalidades/
    │   ├── catalogo/
    │   ├── carrito/
    │   ├── productos/
    │   ├── inventario/
    │   ├── ventas/
    │   ├── avisos/
    │   └── acceso/
    ├── componentes/
    └── servicios/
```

* **`app/`:** inicio de la aplicación y navegación.  
* **`funcionalidades/`:** pantallas y lógica agrupadas por área.  
* **`componentes/`:** elementos reutilizables entre distintas funcionalidades.  
* **`servicios/`:** configuración y utilidades compartidas para comunicarse con la API.

La estructura podrá evolucionar según las necesidades reales del proyecto.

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

React mantendrá el carrito mientras el cliente navegue por la aplicación. Por ahora no se persistirá al cerrar la página.

El carrito no reserva ni descuenta stock. Antes de generar la consulta, React solicitará al backend la validación de las cantidades y los precios vigentes.

## **9\. Persistencia y consistencia**

### **9.1. Base de datos**

PostgreSQL almacenará la información persistente necesaria, incluyendo:

* Productos, categorías, variantes y referencias a imágenes.  
* Stock y movimientos.  
* Ventas, ítems y datos históricos.  
* Devoluciones.  
* Solicitudes de aviso.  
* Datos necesarios para el acceso del administrador.

El diseño de tablas y las migraciones se definirán antes de implementar las funcionalidades correspondientes.

### **9.2. Transacciones**

La confirmación de una venta deberá registrar la operación y descontar el stock de todas sus variantes como una sola transacción.

Si hay stock insuficiente o falla una parte de la operación, no deberá confirmarse la venta ni descontarse ninguna unidad.

El registro de una devolución y la reposición de sus unidades también deberán completarse de manera conjunta.

### **9.3. Operaciones simultáneas**

El backend y la base de datos deberán impedir que operaciones simultáneas de venta descuenten más unidades de las disponibles.

El mecanismo concreto de control de concurrencia se elegirá y probará al implementar inventario y ventas.

### **9.4. Historial**

Los datos históricos de una venta, incluidos nombre de producto, talle, color y precio unitario, deberán conservarse aunque posteriormente cambien los datos del catálogo.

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

Las operaciones que modifican datos tendrán protección contra **CSRF**. Se definirá cómo React obtendrá y enviará el token correspondiente según la configuración elegida.

La cookie de sesión y el mecanismo empleado para comunicar el token CSRF cumplen funciones distintas.

### **10.3. Autorización**

Las operaciones privadas deberán validarse en el backend. Ocultar una pantalla o botón en React no será suficiente para proteger la API.

No habrá registro público de administradores en la primera versión.

### **10.4. Contraseñas y credenciales**

Las contraseñas se almacenarán mediante un mecanismo seguro de hash. Las credenciales de base de datos y servicios externos se configurarán por entorno y no se publicarán en el repositorio.

### **10.5. Límite de intentos**

El backend aplicará límites a operaciones sensibles, como inicio de sesión, recuperación de contraseña y generación de consultas por WhatsApp.

Los valores concretos y el mecanismo de control se definirán al implementar cada funcionalidad.

## **11\. Imágenes**

### **11.1. Producción**

Las fotos de los productos se almacenarán en **Cloudflare R2**.

El administrador las cargará desde el panel. Spring Boot gestionará la carga y PostgreSQL conservará las referencias necesarias para asociarlas al producto y color correspondientes.

Las imágenes del catálogo serán públicas. Las operaciones de carga y administración estarán protegidas.

### **11.2. Desarrollo local**

Durante el desarrollo se podrá utilizar almacenamiento local para trabajar sin depender permanentemente de R2.

La configuración del almacenamiento deberá poder cambiarse según el entorno.

### **11.3. Validación y errores**

Antes de aceptar un archivo, el backend deberá validar su tipo y tamaño según los límites que se definan.

La carga a R2 y el guardado de la referencia en PostgreSQL ocurren en sistemas diferentes. Al especificar la funcionalidad se deberá definir cómo manejar los casos en que una de estas operaciones funciona y la otra falla.

Las copias de seguridad deberán contemplar también las imágenes, además de la base de datos.

## **12\. Correo de recuperación**

El backend se integrará con un servicio externo para enviar enlaces de recuperación de contraseña. El proveedor y el mecanismo concreto de envío quedan pendientes.

El enlace tendrá una duración limitada y podrá utilizarse una sola vez.

Si falla el envío, el administrador conservará su contraseña actual. La respuesta pública no deberá revelar si el correo ingresado corresponde a una cuenta existente.

## **13\. Integración con WhatsApp**

La primera versión utilizará WhatsApp para:

* Que el cliente envíe manualmente la consulta preparada desde el carrito.  
* Que el administrador envíe manualmente avisos de reposición.

No se integrará una API de envío automático de mensajes.

El sistema no podrá confirmar que el usuario haya enviado un mensaje únicamente porque se abrió WhatsApp. Por eso, el administrador marcará los avisos como enviados manualmente.

Los datos ingresados para preparar una consulta se utilizarán para generar el mensaje y no se conservarán como un historial de consultas.

## **14\. Manejo de errores**

El frontend deberá mostrar mensajes comprensibles cuando una operación no pueda completarse.

Entre los casos que se deberán contemplar:

| Situación | Comportamiento esperado |
| ----- | ----- |
| Stock insuficiente al confirmar una venta. | Se informa el problema y no se registra ni descuenta ninguna parte de la venta. |
| Cambio de precio o stock en el carrito. | Se informa al cliente y se le permite revisar o ajustar el carrito antes de continuar. |
| Falla en la carga de una imagen. | Se informa el error y no se presenta la foto como cargada correctamente. |
| Falla en el envío del correo de recuperación. | Se mantiene la contraseña actual y se ofrece una indicación general para volver a intentar, sin revelar si existe la cuenta. |
| WhatsApp no está disponible. | El catálogo podrá seguir consultándose; no se registra una venta ni cambia el stock. |
| La base de datos no está disponible. | Las operaciones que dependen de ella no podrán completarse y se informará el error sin confirmar cambios parciales. |

El formato técnico uniforme de los errores de la API se definirá más adelante.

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

* Versiones concretas de Java, Spring Boot, React y demás dependencias.  
* Bibliotecas del frontend para navegación, formularios, estilos y solicitudes HTTP.  
* Proveedor y mecanismo de envío de correos.  
* Diseño de la API y formato uniforme de errores.  
* Herramienta de migraciones de base de datos.  
* Mecanismo de control de concurrencia del stock.  
* Tipo y tamaño máximo de las imágenes.  
* Normalización de números de teléfono y límites de intentos.  
* Frecuencia y ubicación de los respaldos, y procedimiento de restauración.  
* Configuración concreta del proxy, cookies y CSRF en cada entorno.  
* Proveedor definitivo de producción.

## **18\. Relación con las especificaciones**

Antes de implementar una funcionalidad, se redactará su especificación en `specs/`. Allí se detallarán su comportamiento, reglas, criterios de aceptación y casos de error.

La arquitectura podrá ajustarse si una especificación o la implementación revela una necesidad nueva. Las decisiones modificadas deberán quedar reflejadas en la documentación.

