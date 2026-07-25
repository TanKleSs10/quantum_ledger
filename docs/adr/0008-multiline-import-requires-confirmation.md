# ADR-0008: La importacion multilinea requiere confirmacion

## Estado

Aceptado.

## Contexto

El usuario necesita migrar anotaciones existentes sin registrar cada movimiento
por separado. Guardar inmediatamente un bloque completo aumenta el impacto de un
error y reenviar el mismo mensaje puede duplicar hechos financieros.

Las compras realizadas con tarjeta de credito y el pago posterior de la tarjeta
tambien deben conservar efectos contables diferentes.

## Decision

Un bloque con varias lineas financieras crea una vista previa temporal. Cada linea
se valida de forma independiente y ningun movimiento se crea hasta que el usuario
confirma el lote mediante su codigo corto.

La confirmacion es atomica e idempotente para todas las lineas validas. Las lineas
invalidas se reportan y nunca se convierten en movimientos.

Una compra con tarjeta de credito es `EXPENSE` desde la cuenta TDC. El pago desde
una cuenta bancaria hacia la TDC es `TRANSFER` y no suma de nuevo al gasto.

## Consecuencias

- UC-27 entra al MVP como importacion textual, no como importacion de archivos;
- el modelo incluye lote y lineas temporales separados de `MovementDraft`;
- el evento externo protege contra reintentos y el hash advierte reenvios recientes;
- la categorizacion por keyword puede ejecutarse al confirmar;
- la IA no se invoca obligatoriamente por cada linea;
- CSV, estados de cuenta y sincronizacion bancaria permanecen excluidos.
