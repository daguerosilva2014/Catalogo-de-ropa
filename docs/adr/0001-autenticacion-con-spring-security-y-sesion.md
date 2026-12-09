# ADR 0001: Autenticación con Spring Security, sesión y CSRF por cookie

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

El panel tiene un único administrador. La arquitectura ya definía sesión con cookies (no tokens en el navegador), protección CSRF y validación de permisos en el backend. Faltaba elegir cómo implementarlo.

## Decisión

- Usar **Spring Security** para autenticar, proteger rutas, gestionar la sesión y aplicar CSRF. Las contraseñas se guardan con **BCrypt**.
- El inicio de sesión es un endpoint JSON propio (`POST /api/acceso/login`) que usa el `AuthenticationManager` de Spring Security y guarda el contexto en la sesión HTTP. Una solicitud privada sin sesión recibe `401`; no hay redirecciones del lado del servidor.
- **Sesiones en memoria** del servidor (Tomcat), con un vencimiento de 8 horas de inactividad. La cookie es `HttpOnly`, `Secure` en producción y `SameSite=Lax`.
- Para invalidar todas las sesiones al recuperar la contraseña, el administrador tiene una **versión de credenciales** que se incrementa con cada cambio. La sesión guarda la versión con la que se creó, y un filtro rechaza las sesiones con una versión anterior.
- **CSRF** con el patrón para SPAs: el token viaja en la cookie legible `XSRF-TOKEN` y React lo envía en el header `X-XSRF-TOKEN`.

## Alternativas consideradas

- **Implementación manual** (filtro propio con `HttpSession`): permite ver todo el mecanismo, pero es fácil equivocarse con la fijación de sesión, CSRF o los encabezados de seguridad.
- **JWT en el navegador:** descartado por la arquitectura. Guardarlo en JavaScript lo expone ante XSS, y revocarlo es más complejo.
- **Spring Session JDBC:** las sesiones sobrevivirían a los reinicios y podrían buscarse por usuario, pero suma una dependencia y una tabla que todavía no hacen falta.

## Consecuencias

- Reiniciar el backend cierra la sesión del administrador. Con un único usuario se acepta.
- Las sesiones en memoria y el contador de intentos asumen **una sola instancia** del backend. Si en el futuro hubiera varias, habría que revisar esta decisión.
- La configuración de Spring Security tiene su propia curva de aprendizaje, pero es la forma estándar en el ecosistema.
