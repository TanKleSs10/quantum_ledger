# ADR-0002: Una tabla de movimientos con origen y destino

## Estado

Aceptado.

## Contexto

Gastos, ingresos y transferencias comparten fecha, monto, descripcion y auditoria,
pero afectan cuentas y resumen de forma distinta. Separarlos en tablas duplicaria
consultas y reglas.

## Decision

Usar `movements` con `movement_type` igual a `EXPENSE`, `INCOME` o `TRANSFER`.
El monto siempre es positivo.

- gasto: cuenta origen;
- ingreso: cuenta destino;
- transferencia: origen y destino diferentes;
- transferencia: sin categoria y sin impacto en ingreso o gasto.

## Consecuencias

- checks de base validan combinaciones por tipo;
- consultas de saldo interpretan el tipo y las dos cuentas;
- `Movement.account` debe migrar a campos explicitos;
- ingreso y transferencia pueden agregarse sin nuevas tablas;
- una transferencia se persiste atomicamente como un hecho.
