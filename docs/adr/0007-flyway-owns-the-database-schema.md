# ADR-0007: Flyway controla el esquema de base de datos

## Estado

Aceptado para la siguiente fase de implementacion.

## Contexto

Hibernate usa `ddl-auto: update` y no existen migraciones. Esto impide reproducir,
auditar y revertir la evolucion del esquema de manera confiable.

## Decision

Flyway sera la unica herramienta que crea o modifica el esquema. Hibernate usara
`ddl-auto: validate` despues de adoptar y probar el baseline.

Las migraciones son incrementales, revisables y separan columnas aditivas, backfill,
constraints y eliminacion de legacy.

## Consecuencias

- se agrega dependencia y directorio de migraciones;
- bases existentes se auditan y respaldan antes del baseline;
- cada cambio de entidad que altera esquema incluye migracion;
- pruebas levantan PostgreSQL y aplican migraciones desde cero;
- un despliegue no depende de inferencia automatica de Hibernate.
