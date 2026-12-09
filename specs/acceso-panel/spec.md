# Acceso al panel de administración

**Estado:** decisiones tomadas; plan técnico en [plan.md](plan.md).

## Objetivo y alcance

Permitir que el único administrador de la primera versión acceda al panel privado con correo y contraseña, cierre su sesión y recupere su contraseña por correo. Las operaciones privadas deben estar protegidas también en el servidor.

No habrá registro público de administradores ni cuentas de clientes. El desarrollador creará manualmente la cuenta inicial de administrador mediante un comando de administración del backend.

## Creación de la cuenta inicial

El desarrollador ejecutará un comando de administración del backend para crear la cuenta inicial. El comando pedirá el correo y la contraseña (dos veces, para confirmarla) de forma interactiva; la contraseña se ingresará sin mostrarse en pantalla y no se pasará como argumento ni se guardará en el código o en el historial de comandos. La contraseña inicial deberá cumplir las mismas condiciones que la nueva contraseña de recuperación.

El comando validará los datos y guardará la contraseña mediante un hash seguro. Si ya existe una cuenta de administrador, no creará otra ni modificará la existente. Ante un error, informará que no pudo crearla sin exponer la contraseña. El comando se ejecuta como un modo del propio backend (`java -jar <jar> crear-admin`); el detalle está en el plan técnico.

## Comportamiento

### Inicio de sesión y acceso

1. El administrador ingresa su correo y contraseña en la pantalla de acceso.
2. El backend verifica las credenciales. Si son válidas, crea una sesión y el navegador la identifica mediante una cookie.
3. El administrador autenticado puede acceder al panel y ejecutar las operaciones privadas.
4. Ante credenciales inválidas, no se concede acceso y la interfaz informa que no pudo iniciar sesión.
5. Una persona sin sesión que intente entrar al panel es dirigida a la pantalla de acceso. El backend rechaza las operaciones privadas sin autorización, independientemente de la interfaz.
6. Se limitan los intentos fallidos de inicio de sesión: como máximo 5 por correo y 20 por dirección IP cada 15 minutos. Al superarlos, se rechaza el intento sin verificar las credenciales y se informa que se debe esperar.
7. La sesión vence tras 8 horas de inactividad.

### Cierre de sesión

El administrador puede cerrar sesión. El backend invalida la sesión; con ella ya no se puede acceder a operaciones privadas.

Al establecer una nueva contraseña mediante recuperación, se invalidan todas las sesiones existentes del administrador.

### Recuperación de contraseña

1. El administrador solicita la recuperación ingresando su correo.
2. El sistema utiliza un servicio externo de correo para enviar un enlace que permite establecer una contraseña nueva.
3. La respuesta pública no revela si el correo corresponde a una cuenta existente. Los pedidos de recuperación se limitan a 3 por correo y 10 por dirección IP por hora.
4. El enlace vence a los 30 minutos y puede utilizarse una sola vez. La nueva contraseña debe tener entre 8 y 64 caracteres e incluir una mayúscula, una minúscula, un número y un carácter especial. Se considera especial cualquier carácter que no sea letra, número ni espacio; los espacios se permiten pero no cuentan como especial, y las letras con acento o «ñ» cuentan como mayúsculas o minúsculas. Además, la contraseña no puede superar los 72 bytes en UTF-8 (límite de BCrypt), lo que solo ocurre con muchos acentos, símbolos o emojis.
5. Si falla el envío del correo, se conserva la contraseña actual. Para no revelar si existe la cuenta, la respuesta es siempre la misma, exista o no la cuenta y se envíe o no el correo: «Si el correo corresponde a una cuenta, recibirás un enlace en unos minutos. Si no llega, volvé a intentarlo». La falla de envío queda registrada en los logs.
6. Solicitar un nuevo enlace invalida los enlaces anteriores no utilizados.

## Seguridad y datos

- Las contraseñas se almacenan mediante un mecanismo seguro de hash, nunca en texto plano. Las credenciales y secretos se configuran por entorno y no se publican en el repositorio.
- La cookie de sesión usa `HttpOnly`, `Secure` en producción y `SameSite=Lax`. Las operaciones que modifican datos cuentan con protección CSRF: el backend entrega el token en la cookie `XSRF-TOKEN` y React lo reenvía en el header `X-XSRF-TOKEN`.
- El enlace de recuperación contiene un token aleatorio; en la base se guarda solo su hash.
- El sistema registra en los logs de la aplicación los inicios de sesión exitosos y fallidos, los bloqueos por límite de intentos, los pedidos de recuperación, las fallas de envío y los cambios de contraseña, con el correo parcialmente enmascarado y la dirección IP. Nunca registra contraseñas, tokens ni enlaces. La conservación de los logs depende de la plataforma de despliegue.
- En el sistema publicado, la comunicación se realiza mediante HTTPS.

## Criterios de aceptación

- El comando permite crear la cuenta inicial con datos válidos; si ya existe un administrador, no crea otra cuenta ni modifica la existente.
- Con credenciales válidas, el administrador obtiene una sesión y puede acceder al panel y a sus operaciones privadas.
- Con credenciales inválidas, no obtiene acceso. Una solicitud privada sin sesión válida es rechazada por el backend, incluso si se envía directamente a la API.
- Al cerrar sesión, la sesión invalidada deja de permitir operaciones privadas.
- La recuperación permite establecer una nueva contraseña con un enlace vigente; a los 30 minutos el enlace vence, y un enlace vencido o ya utilizado no permite hacerlo.
- Las respuestas públicas de recuperación no revelan si el correo pertenece a una cuenta. Si falla el envío, la contraseña anterior se conserva y se informa de forma general.
- Se aplican límites a los intentos de inicio de sesión y recuperación. Las operaciones que modifican datos están protegidas contra CSRF.
- La nueva contraseña solo se acepta si tiene entre 8 y 64 caracteres (y no más de 72 bytes) e incluye una mayúscula, una minúscula, un número y un carácter especial.
- La contraseña no se almacena en texto plano ni aparece, junto con los enlaces de recuperación, en los registros.

## Decisiones tomadas

- Autenticación, sesión y CSRF con Spring Security; hash BCrypt ([ADR 0001](../../docs/adr/0001-autenticacion-con-spring-security-y-sesion.md)).
- Persistencia con Spring Data JPA y migraciones con Flyway ([ADR 0002](../../docs/adr/0002-persistencia-jpa-y-migraciones-flyway.md)).
- Sesiones en memoria; la invalidación tras recuperar la contraseña usa una versión de credenciales del administrador.
- Límite de intentos con un contador propio en memoria (válido mientras haya una sola instancia del backend).
- Correo por SMTP; en desarrollo, Mailpit. El proveedor de producción se elige al desplegar.
- Rutas bajo `/api/acceso/**`, operaciones privadas bajo `/api/admin/**` y errores con `ProblemDetail` (RFC 9457). Detalle en el plan técnico.

## Fuentes

- [Visión y alcance](../../docs/01%20-%20Visión%20y%20alcance%20del%20proyecto.md), secciones 6.7 y 8.
- [Requisitos y reglas de negocio](../../docs/02%20-%20Requisitos%20y%20reglas%20de%20negocio.md), RF-48 a RF-51 y RNF-01 a RNF-07, RNF-17 y RNF-22.
- [Modelo de dominio](../../docs/03%20-%20Dominio.md), sección 13.
- [Arquitectura](../../docs/04%20-%20Arquitectura.md), secciones 7, 8, 10, 12 y 14.
- [Plan de desarrollo](../../docs/05%20-%20Plan%20de%20desarrollo.md), etapas 1 y 2.
