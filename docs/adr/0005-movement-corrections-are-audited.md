# ADR-0005: Las correcciones de movimientos son auditadas

## Estado

Aceptado.

## Contexto

Los usuarios necesitan corregir errores sin perder trazabilidad. Actualizar o
eliminar directamente un hecho financiero impide explicar cambios historicos.

## Decision

Antes de editar o anular se guarda `MovementRevision` con la version anterior. El
movimiento usa version optimista. Anular cambia estado a `VOIDED`; nunca borra.

Una correccion estructural incompleta usa draft `UPDATE` y no cambia el hecho hasta
estar completa.

## Consecuencias

- consultas ordinarias excluyen anulados;
- auditoria conserva actor, fecha, motivo y snapshot;
- conflictos de version no sobrescriben cambios;
- corregir periodos cerrados requiere confirmacion adicional;
- revision y movimiento se guardan atomicamente.
