# ADR-0004: Un draft no es un movimiento

## Estado

Aceptado.

## Contexto

Guardar datos incompletos como movimientos contamina saldos y resumen. Mantener un
estado conversacional que espera la siguiente respuesta bloquea o interpreta mal
nuevos mensajes.

## Decision

Una entrada textual incompleta crea `MovementDraft` con codigo corto. Pueden existir
varios drafts y se resuelven explicitamente con `/pendiente`.

Los mensajes libres posteriores no completan drafts por contexto. Un draft no
participa en consultas financieras.

## Consecuencias

- completar crea o actualiza un movimiento en una transaccion;
- fallar conserva el draft abierto sin hecho parcial;
- `/pendientes` muestra recuperacion accionable;
- recordatorios usan una cola generica y limitada;
- imagenes y audios no crean drafts.
