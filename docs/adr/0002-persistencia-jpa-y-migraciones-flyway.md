# ADR 0002: Persistencia con Spring Data JPA, migraciones con Flyway y pruebas con Testcontainers

- **Estado:** aceptada
- **Fecha:** 2026-12-01

## Contexto

La etapa de acceso crea las primeras tablas. Había que elegir cómo acceder a los datos, cómo versionar el esquema y contra qué base correr las pruebas de integración.

## Decisión

- **Spring Data JPA** (Hibernate) para entidades y repositorios.
- **Flyway** para el esquema: migraciones SQL versionadas en `backend/src/main/resources/db/migration` (`V1__...sql`). Hibernate solo **valida** el esquema (`ddl-auto=validate`) y nunca lo modifica.
- **Testcontainers** con PostgreSQL 17 para las pruebas de integración, con la misma versión que Compose.

## Alternativas consideradas

- **JdbcClient (SQL directo):** más explícito, pero con más código repetitivo cuando crezca el modelo de catálogo y ventas.
- **Liquibase:** más potente (rollbacks, formatos XML/YAML), pero agrega una capa innecesaria. Flyway usa SQL plano.
- **H2 en memoria para las pruebas:** más rápido y sin Docker, pero es otro motor. Podría ocultar diferencias de SQL o de locking que importarán en el stock.

## Consecuencias

- Correr `mvn test` requiere Docker disponible.
- Cada cambio de esquema es una nueva migración. Las migraciones ya aplicadas no se editan.
- Hay que entender el ciclo de vida de las entidades JPA y las transacciones, algo que también se va a necesitar para el control de concurrencia del stock.
