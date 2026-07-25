# Plan de implementacion del MVP de Quantum Ledger

## 1. Objetivo

Entregar un asistente financiero textual que permita registrar y corregir gastos,
consultar movimientos y entender el periodo actual con baja friccion, aislamiento
por perfil y costo operativo medible.

El MVP valida que el producto sea:

- util de forma recurrente;
- rapido para registrar;
- confiable con datos financieros;
- mantenible sin duplicar reglas;
- sostenible en infraestructura e IA.

## 2. Alcance cerrado

### Incluido

- UC-01 iniciar o validar canal durante la etapa MVP;
- UC-03 seleccionar perfil cuando exista mas de uno;
- UC-04 configurar perfil y plantilla financiera;
- UC-05 crear, listar y desactivar cuentas;
- UC-06 registrar gasto desde texto;
- UC-08 registrar transferencias entre cuentas propias;
- UC-09 resolver categoria por keyword;
- UC-10 sugerir categoria con IA sin confirmacion automatica;
- UC-11 aprender keyword confirmada;
- UC-12 resolver categorizacion pendiente;
- UC-13 listar movimientos recientes;
- UC-14 consultar resumen del periodo;
- UC-15 calcular periodo;
- UC-19 resolver capturas incompletas;
- UC-20 editar o anular movimientos;
- UC-21 recordar capturas pendientes con limites;
- UC-27 importar movimientos desde texto multilinea.

### Preparado en esquema, sin interfaz completa

- tipo `INCOME`;
- presupuesto por periodo;
- dimensiones financieras como campos opcionales futuros.

### Excluido

- autorizacion web definitiva;
- imagenes y audio;
- asistente conversacional;
- busqueda web;
- metas y fondo de emergencia;
- deuda y tarjetas avanzadas;
- comparativos historicos y recomendaciones complejas;
- CSV, archivos bancarios, sincronizacion automatica y multiples monedas.

## 3. Flujo vertical de referencia

```text
mensaje textual
  -> resolver identidad y perfil
  -> distinguir movimiento individual o lote multilinea
  -> validar entrada o crear vista previa
  -> resolver cuenta
  -> resolver keyword o sugerencia
  -> persistir movimiento, draft o lote temporal
  -> confirmar lote antes de crear sus movimientos
  -> responder con referencia publica
  -> listar y resumir
  -> corregir sin perder auditoria
```

Cada incremento debe mantener este flujo ejecutable. No se aceptan capas o tablas
sin un caso de uso que las consuma en la fase correspondiente.

## 4. Orden de implementacion

### Incremento 0: control del esquema

**Objetivo:** dejar de depender de cambios implicitos de Hibernate.

Trabajo:

- incorporar Flyway;
- documentar y respaldar el esquema actual;
- crear baseline para instalaciones nuevas y estrategia para bases existentes;
- cambiar Hibernate de `update` a `validate` despues de migrar;
- separar configuracion local, pruebas y produccion;
- mantener `show-sql` solo para desarrollo.

Pruebas:

- aplicacion inicia sobre base vacia;
- migraciones se aplican una vez;
- aplicacion inicia sobre esquema migrado sin cambios adicionales;
- una migracion fallida no deja una version marcada como correcta.

### Incremento 1: propiedad y aislamiento

**Casos:** UC-01, UC-03, UC-04 y UC-05.

Trabajo:

- hacer obligatoria la propiedad de perfil en cuentas;
- validar que el perfil activo pertenece al usuario de la identidad;
- normalizar alias con unicidad por perfil;
- separar plantilla financiera de identidad y usuario;
- definir consultas siempre filtradas por perfil.

Pruebas:

- un usuario no accede a perfiles ajenos;
- una identidad no selecciona perfil de otro usuario;
- cuentas con mismo alias pueden existir en perfiles distintos;
- alias duplicado en el mismo perfil es rechazado.

### Incremento 2: registro textual e importacion inicial

**Casos:** UC-06, UC-08, UC-09, UC-13 y UC-27.

Trabajo:

- conectar `MovementInputService` con `CreateMovementUseCase`;
- usar DTO validado como frontera;
- resolver cuenta dentro del perfil;
- resolver categoria por keyword del perfil y luego global;
- persistir monto positivo, fecha, descripcion y entrada original;
- soportar `origen -> destino` para transferencias;
- registrar compras TDC como gastos y pagos de TDC como transferencias;
- generar referencia publica;
- devolver confirmacion breve;
- listar ultimos 10 con limite validado;
- detectar bloques multilinea y validar cada linea de forma independiente;
- crear vista previa temporal con codigo, conteos y errores;
- confirmar todas las lineas validas en una sola transaccion;
- usar idempotencia por evento externo y advertencia por hash reciente;
- evitar llamadas de IA por cada linea importada.

Pruebas:

- fecha omitida usa fecha actual controlable por `Clock`;
- monto invalido no persiste;
- cuenta ajena no persiste;
- keyword del perfil tiene prioridad sobre global;
- movimiento y respuesta usan el mismo valor persistido;
- listado no mezcla perfiles ni movimientos anulados;
- compra TDC suma una vez y su pago no incrementa gastos;
- transferencia exige origen y destino diferentes del mismo perfil;
- un lote sin confirmar no aparece en movimientos o resumen;
- una linea invalida no produce movimiento;
- una falla al confirmar no deja importacion parcial;
- repetir evento o confirmacion no duplica movimientos.

### Incremento 3: categorizacion asistida

**Casos:** UC-10, UC-11 y UC-12.

Trabajo:

- llamar IA fuera de transacciones de base de datos;
- validar respuesta estructurada y categoria permitida;
- crear categorizacion pendiente para toda sugerencia de IA;
- implementar comandos con referencia de movimiento;
- aprender keyword solo tras confirmacion humana;
- degradar correctamente cuando IA no este disponible.

Pruebas:

- confianza alta no confirma ni aprende;
- respuesta invalida produce pendiente util;
- categoria ajena o inactiva es rechazada;
- aceptar actualiza movimiento, keyword y pendiente atomicamente;
- falla de IA no impide registrar un gasto valido;
- pruebas no llaman OpenAI real.

### Incremento 4: captura sin friccion

**Casos:** UC-19 y UC-21.

Trabajo:

- crear draft `CREATE` cuando falte un dato esencial;
- generar codigo de cinco letras;
- implementar `/pendientes` y `/pendiente`;
- conservar campos ya validados;
- permitir varios drafts sin secuestrar mensajes libres;
- usar cola generica para recordatorios;
- cancelar notificaciones al completar, cancelar o expirar.

Pruebas:

- un draft no aparece en movimientos o resumen;
- codigo ajeno responde como no encontrado;
- completar crea movimiento y cierra draft en una transaccion;
- un fallo conserva draft abierto sin movimiento parcial;
- mensajes nuevos se registran aunque existan drafts;
- recordatorios son idempotentes y no contienen datos sensibles.

### Incremento 5: correcciones auditadas

**Caso:** UC-20.

Trabajo:

- agregar referencia publica estable y version optimista;
- editar campos simples con validacion completa;
- usar draft `UPDATE` para cambios estructurales incompletos;
- guardar revision inmutable antes de cambiar;
- anular logicamente con motivo;
- excluir anulados de consultas ordinarias.

Pruebas:

- cada cambio conserva snapshot anterior;
- conflicto de version no sobrescribe cambios;
- editar otro perfil es imposible;
- anulacion conserva fila y crea revision;
- un draft `UPDATE` abierto no altera el movimiento vigente;
- correccion fallida deja version anterior intacta.

### Incremento 6: periodo y resumen

**Casos:** UC-14 y UC-15.

Trabajo:

- calcular rango con `Clock` y fecha de referencia;
- consultar movimientos activos por perfil y rango;
- excluir transferencias cuando se habiliten;
- agrupar por categoria;
- comparar con presupuesto del periodo si existe;
- responder con cifras y limitaciones de datos.

Pruebas:

- limites del periodo son consistentes;
- dias inexistentes siguen una politica unica;
- anulados y drafts no cuentan;
- categoria pendiente cuenta en total y aparece separada;
- resumen vacio no falla;
- presupuesto ausente se comunica sin inventar disponible.

### Incremento 7: observabilidad del MVP

Trabajo:

- eventos o metricas para registro iniciado, completado y fallido;
- latencia por etapa;
- drafts creados y resueltos;
- categorias deterministas, pendientes y confirmadas;
- errores y costo de IA;
- redaccion de datos sensibles en logs;
- health checks de base y dependencias externas.

No se registran texto crudo, descripcion, monto, cuenta, prompt o respuesta de IA
en metricas.

## 5. Matriz de componentes

|Incremento|Entrada|Caso de uso|Persistencia|Salida|
|---|---|---|---|---|
|0|Arranque|Migracion|Flyway schema history|Aplicacion valida esquema|
|1|Comandos perfil/cuenta|Profile y Account use cases|Profile, template, Account|Confirmacion o validacion|
|2|Texto individual o multilinea|Movement e Import use cases|Movement, ImportBatch e ImportLine|Referencia o vista previa|
|3|Descripcion sin keyword|ResolveCategoryUseCase|Pending y Keyword confirmada|Comando de categoria|
|4|Texto incompleto|MovementDraftUseCase|Draft y NotificationQueueItem|Comando `/pendiente`|
|5|Comando movimiento|EditMovementUseCase|Revision y Movement|Antes y ahora|
|6|`/resumen`|SummaryUseCase|Solo lectura|Resumen del periodo|
|7|Todos|Observabilidad|Metricas sin contenido|Indicadores operativos|

## 6. Estrategia de pruebas

### Unitarias

- parsers y normalizadores;
- separacion de lineas y deteccion gasto/transferencia;
- calculador de periodos;
- reglas de tipo de movimiento;
- generacion de comandos y referencias;
- politicas de categorizacion;
- resultados de use cases sin Spring cuando sea razonable.

### Integracion

- repositories contra PostgreSQL real de prueba;
- constraints e indices;
- transacciones de movimiento, draft, revision y keyword;
- confirmacion atomica e idempotente de lotes;
- migraciones desde baseline;
- control optimista de concurrencia.

No se recomienda H2 para validar SQL especifico, indices parciales o checks de
PostgreSQL. La implementacion puede incorporar Testcontainers cuando comience el
modelo fisico.

### Contrato

- comandos reconocidos;
- DTOs de entrada y salida;
- respuestas estructuradas de IA simuladas;
- adaptador de Telegram sin llamadas de red.

### Seguridad

- aislamiento por usuario y perfil;
- referencias cortas ajenas;
- canales revocados;
- logs sin datos sensibles;
- entradas largas o malformadas;
- intentos repetidos e idempotencia.

## 7. Criterios de salida del MVP

Funcionales:

- el flujo textual funciona de extremo a extremo;
- la migracion multilinea requiere una sola confirmacion y no duplica movimientos;
- errores no dejan datos parciales;
- el usuario puede consultar, corregir y anular;
- una falla de IA no interrumpe el registro;
- respuestas indican que se guardo y que falta.

Tecnicos:

- esquema versionado y validado;
- repositories aislados por perfil;
- casos de uso sin dependencia directa de Telegram;
- pruebas de integracion sobre PostgreSQL;
- secretos fuera del repositorio;
- logs y metricas sin contenido financiero.

Producto:

- se puede medir tiempo de registro;
- se puede medir finalizacion y abandono;
- se puede medir resolucion de drafts;
- se puede medir uso recurrente;
- se puede medir costo de IA por usuario activo.

Los umbrales numericos se fijan despues de una prueba controlada y no se inventan
antes de tener usuarios reales.

## 8. Definition of Done por cambio

Un cambio se termina cuando:

1. referencia un caso de uso aprobado;
2. respeta el ER y una migracion versionada si cambia datos;
3. incluye camino principal, errores y autorizacion;
4. tiene pruebas proporcionales al riesgo;
5. no expone entidades en contratos externos;
6. no registra datos financieros sensibles;
7. actualiza documentacion canonica si cambia comportamiento;
8. puede revertirse o migrarse sin perder historia.

## 9. Dependencias entre documentos

```text
conceptual_model.md
  -> use_cases_and_flows.md
  -> entity_relationship_model.md
  -> physical_data_model.md
  -> mvp_implementation_plan.md
  -> migraciones y codigo
```

Los ADRs conservan decisiones transversales para que una refactorizacion no cambie
silenciosamente reglas aprobadas.
