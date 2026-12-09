# Tareas: acceso al panel

Cada tarea deja el proyecto compilando y con sus pruebas pasando.

- [x] 1. Persistencia: dependencias JPA, Flyway y Testcontainers; migración `V1`, entidad y repositorio de `Administrador`; prueba de integración del repositorio.
- [x] 2. `PoliticaContrasena` con sus pruebas unitarias.
- [x] 3. Comando `crear-admin` con BCrypt; pruebas de alta válida, contraseña inválida y administrador existente; documentarlo en el README.
- [x] 4. Spring Security: configuración base, `401` en `/api/admin/**`, CSRF para SPA, endpoints de login, sesión y logout; pruebas de integración.
- [x] 5. `LimitadorDeIntentos` aplicado al login (unitarias y `429` en integración); registro de eventos sin datos sensibles.
- [x] 6. Mailpit en Compose; recuperación: token, envío, confirmación, invalidación de sesiones por versión de credenciales; pruebas de integración.
- [x] 7. Frontend: React Router, `api.js`, sesión, ruta protegida, login y panel mínimo; Vitest con sus pruebas.
- [x] 8. Frontend: pantallas de recuperación y nueva contraseña con sus pruebas.
- [ ] 9. Verificación manual de punta a punta (alta, login, logout, recuperación con Mailpit); actualizar README y `docs/04 - Arquitectura.md` (decisiones resueltas).
