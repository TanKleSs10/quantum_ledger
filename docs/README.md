# Documentacion de Quantum Ledger

## Orden de lectura

1. [`conceptual_model.md`](conceptual_model.md): vision, lenguaje y reglas del
   producto.
2. [`use_cases_and_flows.md`](use_cases_and_flows.md): comportamiento operativo
   canonico.
3. [`entity_relationship_model.md`](entity_relationship_model.md): modelo logico y
   cardinalidades.
4. [`physical_data_model.md`](physical_data_model.md): propuesta PostgreSQL y
   migraciones.
5. [`mvp_implementation_plan.md`](mvp_implementation_plan.md): orden ejecutable,
   pruebas y alcance cerrado.
6. [`adr/README.md`](adr/README.md): decisiones arquitectonicas aceptadas.

## Fuentes canonicas

|Pregunta|Documento|
|---|---|
|Que producto y reglas se construyen|`conceptual_model.md`|
|Como se comporta cada flujo|`use_cases_and_flows.md`|
|Que datos existen y como se relacionan|`entity_relationship_model.md`|
|Como se representa en PostgreSQL|`physical_data_model.md`|
|En que orden se implementa el MVP|`mvp_implementation_plan.md`|
|Por que se eligio una decision transversal|`adr/`|

## Documentos anteriores

`arquitecture.md`, `engineering_design.md`, `chat_flow.md` y `event_bus.md`
conservan notas tecnicas y de aprendizaje. Cuando contradigan los documentos
canonicos, deben actualizarse antes de implementar el area afectada.

`conceptual_model.md` todavia conserva detalle historico de algunos casos de uso.
Hasta completar su reduccion, cualquier cambio operativo se realiza primero en
`use_cases_and_flows.md` y despues se verifica que el resumen conceptual no lo
contradiga. No se debe agregar nueva duplicacion.
