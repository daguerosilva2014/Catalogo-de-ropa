# **05 — Plan de desarrollo**

## **1\. Objetivo**

Desarrollar el sistema de forma incremental, partiendo de los requisitos y el modelo de dominio acordados. Cada funcionalidad importante tendrá una especificación antes de implementarse.

La primera versión estará completa cuando un cliente pueda consultar el catálogo y contactar al emprendimiento, y tu hermano pueda administrar productos, stock, ventas, devoluciones y avisos desde el panel.

## **2\. Antes de implementar**

Primero hay que reunir en el proyecto los documentos que redactamos:

```
docs/
├── 01-vision.md
├── 02-requisitos-y-reglas-de-negocio.md
├── 03-dominio.md
└── 04-arquitectura.md
```

El documento de requisitos deberá actualizarse con las decisiones posteriores: talles fijos, datos del comprador, canal «Otro», motivo opcional de devolución y conservación histórica de los datos de venta.

## **3\. Etapas**

### **Etapa 1\. Preparación del proyecto**

**Objetivo:** contar con una base local ejecutable.

**Trabajo:**

* Crear la estructura del repositorio y agregar la documentación.  
* Preparar el backend con Java y Spring Boot.  
* Preparar el frontend con React.  
* Configurar PostgreSQL para desarrollo local.  
* Configurar la conexión entre React y la API.  
* Agregar instrucciones para ejecutar el proyecto y sus pruebas.

**Resultado esperado:** se pueden iniciar el frontend, el backend y la base de datos en una computadora de desarrollo.

### **Etapa 2\. Acceso al panel**

**Objetivo:** proteger las funcionalidades que usará tu hermano.

**Trabajo:**

* Crear y configurar la cuenta inicial de administrador.  
* Implementar inicio y cierre de sesión con cookies.  
* Proteger las rutas y operaciones privadas.  
* Implementar la recuperación de contraseña por correo.

**Resultado esperado:** tu hermano puede acceder al panel y recuperar su contraseña. Una persona sin autorización no puede ejecutar operaciones privadas.

### **Etapa 3\. Productos e inventario**

**Objetivo:** permitir la carga de prendas y el control inicial de mercadería.

**Trabajo:**

* Administrar categorías y productos.  
* Crear variantes de talle y color y establecer el precio común de la prenda.  
* Cargar fotos asociadas a los colores.  
* Guardar productos como borrador, publicarlos y despublicarlos.  
* Registrar stock inicial, ingresos y ajustes.  
* Consultar movimientos de stock.

**Resultado esperado:** tu hermano puede cargar prendas y mantener actualizadas sus cantidades disponibles.

### **Etapa 4\. Catálogo y carrito**

**Objetivo:** permitir que los clientes exploren la oferta y preparen una consulta.

**Trabajo:**

* Mostrar productos publicados y su disponibilidad.  
* Navegar por categorías y filtrar por precio y talle.  
* Mostrar el detalle de cada prenda, sus fotos y variantes.  
* Agregar variantes disponibles al carrito.  
* Comprobar precios y stock antes de abrir WhatsApp.  
* Preparar el mensaje con los datos de la consulta.

**Resultado esperado:** un cliente puede explorar el catálogo y enviar una consulta por WhatsApp. El carrito no reserva ni descuenta stock.

### **Etapa 5\. Ventas y devoluciones**

**Objetivo:** registrar las operaciones que cambian el stock después de una compra.

**Trabajo:**

* Registrar y confirmar ventas por distintos canales.  
* Validar stock y descontar todas las unidades en una misma operación.  
* Guardar los datos históricos de la venta.  
* Registrar devoluciones parciales y totales.  
* Reponer el stock de las unidades devueltas.

**Resultado esperado:** tu hermano puede registrar lo que vende y devuelve, y el catálogo refleja el stock actualizado.

### **Etapa 6\. Avisos de reposición**

**Objetivo:** permitir que los interesados reciban un aviso manual cuando vuelva una variante.

**Trabajo:**

* Permitir que los clientes soliciten un aviso.  
* Evitar solicitudes pendientes duplicadas para la misma variante y número.  
* Mostrar los interesados por fecha en el panel.  
* Preparar el mensaje de WhatsApp.  
* Permitir que tu hermano marque manualmente la solicitud como avisada.

**Resultado esperado:** tu hermano puede identificar y contactar a las personas que esperan una variante repuesta.

### **Etapa 7\. Revisión y despliegue**

**Objetivo:** comprobar los flujos completos y preparar la primera publicación.

**Trabajo:**

* Recorrer y probar los flujos desde React hasta la base de datos.  
* Revisar seguridad, errores, accesibilidad y uso desde celulares.  
* Configurar imágenes y correo en el entorno publicado.  
* Publicar la demo con los servicios gratuitos elegidos.  
* Definir y probar copias de seguridad y restauración.  
* Evaluar costo, disponibilidad y alojamiento antes del uso real.

**Resultado esperado:** una demo funcional y una evaluación documentada de lo necesario para que el emprendimiento pueda usar el sistema.

## **4\. Flujo para desarrollar cada funcionalidad**

Para cada funcionalidad importante seguiremos estos pasos:

1. **Especificación:** describir el comportamiento, las reglas, los escenarios y los criterios de aceptación.  
2. **Plan técnico:** decidir cómo se implementará respetando la arquitectura.  
3. **Tareas:** dividir el trabajo en pasos pequeños.  
4. **Implementación:** desarrollar frontend, backend e integración según corresponda.  
5. **Pruebas:** comprobar los criterios de aceptación y los casos de error relevantes.  
6. **Revisión:** mostrar el resultado, resolver diferencias y actualizar la documentación si cambia alguna decisión.

Una estructura posible sería:

```
specs/
└── registrar-venta/
    ├── spec.md
    ├── plan.md
    └── tareas.md
```

## **5\. Condiciones antes del uso real**

Antes de que tu hermano dependa del sistema, deberá poder:

* Cargar y actualizar sus productos.  
* Registrar ingresos, ventas, devoluciones y ajustes.  
* Consultar el historial de stock.  
* Recibir consultas por WhatsApp.  
* Contactar a las personas que solicitaron avisos.

También tendremos que comprobar que el acceso al panel esté protegido, que los datos puedan recuperarse desde una copia de seguridad y que los costos y límites del alojamiento sean aceptables.

## **6\. Cuestiones pendientes**

Quedan por definir, entre otras cosas:

* El proveedor de correo y los detalles del despliegue (incluida la dirección del proxy de la plataforma, si no es una dirección privada: ver `docs/04 - Arquitectura.md`, sección 10.5).  
* La frecuencia de las copias de seguridad y cómo probar su restauración.

Ya definidas:

* Los datos obligatorios para publicar un producto: `specs/productos-e-inventario/spec.md`.  
* Los límites de intentos: `specs/acceso-panel/spec.md` (inicio de sesión y recuperación) y `specs/catalogo-y-carrito/spec.md` (consultas por WhatsApp).  
* Las reglas de validación de teléfonos: `specs/catalogo-y-carrito/spec.md`; las ventas usan la misma regla.

