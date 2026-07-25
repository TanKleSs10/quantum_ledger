# Registros de decisiones arquitectonicas

Los ADRs conservan decisiones aceptadas que afectan varias capas. No reemplazan
casos de uso, ER o modelo fisico.

|ADR|Decision|Estado|
|---|---|---|
|[0001](0001-profile-is-the-financial-ownership-boundary.md)|El perfil es el limite financiero|Aceptado|
|[0002](0002-single-movement-table-with-source-and-destination.md)|Una tabla de movimientos con origen y destino|Aceptado|
|[0003](0003-ai-only-suggests-categories.md)|La IA solo sugiere categorias|Aceptado|
|[0004](0004-draft-is-not-a-movement.md)|Un draft no es movimiento|Aceptado|
|[0005](0005-movement-corrections-are-audited.md)|Las correcciones se auditan|Aceptado|
|[0006](0006-multimodal-and-assistant-are-bounded.md)|Multimedia y asistente estan acotados|Aceptado futuro|
|[0007](0007-flyway-owns-the-database-schema.md)|Flyway controla el esquema|Aceptado|
|[0008](0008-multiline-import-requires-confirmation.md)|La importacion multilinea requiere confirmacion|Aceptado|

Un ADR nuevo usa el siguiente numero y contiene:

1. estado;
2. contexto;
3. decision;
4. consecuencias.

Una decision reemplazada no se borra. Se marca como superada y enlaza el ADR que
la sustituye.
