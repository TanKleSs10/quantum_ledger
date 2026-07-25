# Modelo entidad-relacion de Quantum Ledger

## 1. Proposito

Este documento traduce `conceptual_model.md` a un modelo logico de persistencia.
Define entidades, relaciones, cardinalidades, restricciones e impacto sobre el
esquema actual antes de modificar entidades JPA o crear migraciones.

Los casos de uso que justifican cada entidad se desarrollan en
[`use_cases_and_flows.md`](use_cases_and_flows.md).

No es una orden para implementar todas las tablas al mismo tiempo. Cada entidad
indica la fase que la necesita.

## 2. Principios de modelado

1. `User` representa a la persona y no depende de un canal.
2. Todo dato financiero pertenece a un `FinancialProfile`.
3. Una referencia corta identifica un recurso, pero nunca autoriza acceso.
4. Un draft no es un movimiento y no participa en calculos.
5. Un movimiento no se elimina; se corrige con revision o se anula.
6. Las transferencias se representan como un movimiento con origen y destino.
7. Categorias y keywords globales pueden reutilizarse sin compartir aprendizaje
   privado entre perfiles.
8. El presupuesto efectivo pertenece a un periodo; el perfil solo conserva una
   plantilla.
9. Las fotografias y resultados financieros se calculan inicialmente.
10. Las relaciones obligatorias se protegen en aplicacion y base de datos.
11. Una linea de importacion confirmable no es un movimiento hasta que se vincula
    al hecho creado.

## 3. Fases del esquema

|Marca|Significado|
|---|---|
|`CORE`|Nucleo necesario para registrar y consultar movimientos|
|`NEXT`|Captura sin friccion, correcciones, clasificacion y presupuesto|
|`FUTURE`|Metas, deuda y capacidades financieras posteriores|
|`CALCULATED`|Concepto de dominio sin tabla inicial|

El primer cambio de codigo no debe intentar implementar todas las entidades
`NEXT` y `FUTURE` en una sola migracion.

## 4. Identidad y perfiles

```mermaid
erDiagram
    USER ||--o{ FINANCIAL_PROFILE : owns
    USER ||--o{ USER_CHANNEL_IDENTITY : authorizes
    FINANCIAL_PROFILE o|--o{ USER_CHANNEL_IDENTITY : selected_by
    FINANCIAL_PROFILE ||--o{ ACCOUNT : contains

    USER {
        bigint id PK
        timestamp created_at
    }

    FINANCIAL_PROFILE {
        bigint id PK
        bigint user_id FK
        string name
        int period_start_day
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    USER_CHANNEL_IDENTITY {
        bigint id PK
        bigint user_id FK
        bigint active_profile_id FK
        string channel
        string external_id
        string authorization_status
        timestamp created_at
        timestamp authorized_at
    }

    ACCOUNT {
        bigint id PK
        bigint financial_profile_id FK
        string alias
        string account_type
        string last_four_digits
        boolean active
        timestamp created_at
        timestamp updated_at
    }
```

### USER `CORE`

Raiz de propiedad. No contiene presupuesto, configuracion del chat ni datos de una
cuenta financiera.

Restricciones:

- `id` es interno y nunca se expone como autorizacion;
- no se elimina mientras conserve perfiles o identidades;
- la autenticacion web puede agregar credenciales o proveedores sin cambiar las
  relaciones financieras.

### FINANCIAL_PROFILE `CORE`

Espacio financiero independiente, por ejemplo `Mis finanzas` o `Negocio`.

Restricciones:

- `user_id` es obligatorio;
- `name` es obligatorio y unico por usuario entre perfiles activos;
- `period_start_day` sigue la politica definida por el calculador de periodos;
- desactivar no elimina cuentas, movimientos o presupuestos;
- presupuesto y ahorro no viven directamente en esta entidad.

### USER_CHANNEL_IDENTITY `CORE`

Vincula un canal externo con el usuario. `active_profile_id` solo selecciona el
contexto actual del canal.

Restricciones:

- unico por `(channel, external_id)`;
- `active_profile_id` es opcional durante onboarding;
- el perfil activo debe pertenecer al mismo `user_id`;
- `authorization_status` distingue al menos `PENDING`, `AUTHORIZED` y `REVOKED`;
- revocar un canal no elimina los hechos creados desde el.

### ACCOUNT `CORE`

Cuenta de origen o destino dentro de un perfil.

Restricciones:

- `financial_profile_id` es obligatorio;
- alias normalizado unico por perfil;
- desactivar evita nuevas asignaciones, pero conserva historia;
- no almacena numero completo, CVV ni credenciales;
- el saldo se calcula desde movimientos y no se guarda como columna mutable.

## 5. Registro financiero

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o{ MOVEMENT : records
    ACCOUNT o|--o{ MOVEMENT : source_for
    ACCOUNT o|--o{ MOVEMENT : destination_for
    CATEGORY o|--o{ MOVEMENT : classifies
    USER_CHANNEL_IDENTITY o|--o{ MOVEMENT : created_from
    MOVEMENT ||--o{ MOVEMENT_REVISION : has
    USER ||--o{ MOVEMENT_REVISION : changed_by
    USER_CHANNEL_IDENTITY o|--o{ MOVEMENT_REVISION : changed_from

    MOVEMENT {
        bigint id PK
        bigint financial_profile_id FK
        bigint source_account_id FK
        bigint destination_account_id FK
        bigint category_id FK
        bigint created_from_identity_id FK
        string public_code
        string movement_type
        string status
        decimal amount
        date movement_date
        string description
        string raw_input
        string categorization_status
        string necessity
        string variability
        string planning
        string frequency
        string income_reliability
        bigint version
        timestamp created_at
        timestamp updated_at
        timestamp voided_at
    }

    MOVEMENT_REVISION {
        bigint id PK
        bigint movement_id FK
        bigint changed_by_user_id FK
        bigint changed_from_identity_id FK
        bigint movement_version
        string change_type
        string reason
        json snapshot
        timestamp created_at
    }
```

### MOVEMENT `CORE` y evolucion `NEXT`

Representa un hecho financiero valido. El monto siempre es positivo; el efecto lo
determina `movement_type`.

Restricciones comunes:

- `financial_profile_id`, `public_code`, tipo, estado, monto y fecha son
  obligatorios;
- `amount > 0`;
- `public_code` es unico dentro del perfil;
- las cuentas relacionadas pertenecen al mismo perfil;
- una categoria pertenece al perfil o es global y su tipo es compatible;
- `version` permite control optimista de concurrencia;
- `VOIDED` se excluye de calculos ordinarios;
- una transferencia usa categorizacion `NOT_APPLICABLE`;
- `raw_input` conserva la entrada que produjo la version inicial.

Reglas por tipo:

|Tipo|Cuenta origen|Cuenta destino|Categoria|
|---|---|---|---|
|`EXPENSE`|Obligatoria|Nula|Categoria `EXPENSE` o pendiente|
|`INCOME`|Nula|Obligatoria|Categoria `INCOME` o pendiente|
|`TRANSFER`|Obligatoria|Obligatoria y diferente|Nula|

Dimensiones:

- gasto: `necessity`, `variability`, `planning` y `frequency`;
- ingreso: `income_reliability`;
- valores no aplicables permanecen nulos;
- valores desconocidos usan `UNKNOWN` cuando la dimension si aplica.

`movement_purpose` no se incorpora al modelo objetivo hasta demostrar que aporta
informacion diferente del perfil, categoria y dimensiones. `is_fixed` se reemplaza
por `variability` y no permanece como booleano duplicado.

### MOVEMENT_REVISION `NEXT`

Registro inmutable creado antes de editar o anular un movimiento.

Restricciones:

- nunca se actualiza o elimina;
- `movement_version` identifica la version que fue reemplazada;
- `snapshot` conserva todos los valores financieros anteriores;
- `changed_by_user_id` identifica al propietario que autorizo el cambio;
- `changed_from_identity_id` es opcional y conserva el canal de origen;
- `change_type` distingue `UPDATE` y `VOID`;
- la representacion fisica del snapshot, columnas o JSON estructurado, se decide en
  el diseno fisico.

### Importacion textual por lote `CORE`

UC-27 requiere conservar una vista previa entre la recepcion del bloque y su
confirmacion. No usa `MovementDraft`: sus lineas validas ya estan completas y solo
esperan una confirmacion conjunta.

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o{ MOVEMENT_IMPORT_BATCH : owns
    USER_CHANNEL_IDENTITY o|--o{ MOVEMENT_IMPORT_BATCH : originated_from
    MOVEMENT_IMPORT_BATCH ||--|{ MOVEMENT_IMPORT_LINE : contains
    ACCOUNT o|--o{ MOVEMENT_IMPORT_LINE : source_for
    ACCOUNT o|--o{ MOVEMENT_IMPORT_LINE : destination_for
    MOVEMENT o|--o| MOVEMENT_IMPORT_LINE : created_as

    MOVEMENT_IMPORT_BATCH {
        bigint id PK
        bigint financial_profile_id FK
        bigint origin_identity_id FK
        string public_code
        string idempotency_key
        string content_hash
        string status
        int total_lines
        int valid_lines
        int invalid_lines
        timestamp expires_at
        timestamp confirmed_at
        timestamp created_at
    }

    MOVEMENT_IMPORT_LINE {
        bigint id PK
        bigint import_batch_id FK
        bigint source_account_id FK
        bigint destination_account_id FK
        bigint movement_id FK
        int line_number
        string status
        string movement_type
        decimal amount
        date movement_date
        string description
        string raw_input
        string error_code
    }
```

Restricciones:

- `public_code` es unico dentro del perfil y permite confirmar el lote;
- `idempotency_key` identifica el evento externo del canal cuando esta disponible;
- `content_hash` detecta reenvios recientes, pero no sustituye confirmacion;
- cada numero de linea es unico dentro del lote;
- una linea `VALID` contiene todos los datos necesarios y cuentas del mismo perfil;
- una linea `INVALID` conserva el error, pero nunca referencia un movimiento;
- una linea `IMPORTED` referencia exactamente un movimiento;
- el lote `PREVIEW` no participa en movimientos, saldos o resumenes;
- confirmar de nuevo un lote `COMPLETED` devuelve su resultado sin crear duplicados;
- la retencion de lineas y texto original debe ser limitada por contener datos
  financieros.

## 6. Capturas pendientes y recordatorios

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o{ MOVEMENT_DRAFT : owns
    USER_CHANNEL_IDENTITY o|--o{ MOVEMENT_DRAFT : originated_from
    ACCOUNT o|--o{ MOVEMENT_DRAFT : source_for
    ACCOUNT o|--o{ MOVEMENT_DRAFT : destination_for
    CATEGORY o|--o{ MOVEMENT_DRAFT : proposes
    MOVEMENT o|--o{ MOVEMENT_DRAFT : target_of_update
    MOVEMENT o|--o| MOVEMENT_DRAFT : created_from
    MOVEMENT_DRAFT o|--o{ NOTIFICATION_QUEUE_ITEM : source_for
    USER_CHANNEL_IDENTITY ||--o{ NOTIFICATION_QUEUE_ITEM : delivers_to

    MOVEMENT_DRAFT {
        bigint id PK
        bigint financial_profile_id FK
        bigint origin_identity_id FK
        bigint target_movement_id FK
        bigint completed_movement_id FK
        bigint source_account_id FK
        bigint destination_account_id FK
        bigint category_id FK
        string short_code
        string operation
        string status
        string movement_type
        decimal amount
        date movement_date
        string description
        string raw_input
        timestamp expires_at
        timestamp completed_at
        timestamp created_at
        timestamp updated_at
    }

    NOTIFICATION_QUEUE_ITEM {
        bigint id PK
        bigint movement_draft_id FK
        bigint destination_identity_id FK
        string notification_type
        string source_type
        bigint source_id
        string status
        timestamp scheduled_at
        timestamp sent_at
        int attempts
        string last_error_code
        timestamp created_at
    }
```

### MOVEMENT_DRAFT `NEXT`

Captura parcial que puede crear o actualizar un movimiento.

Restricciones:

- `short_code` contiene cinco letras mayusculas;
- el codigo es unico entre drafts `OPEN` del perfil y nunca funciona como
  autorizacion;
- `operation` es `CREATE` o `UPDATE`;
- `status` es `OPEN`, `COMPLETED`, `CANCELLED` o `EXPIRED`;
- `UPDATE` requiere `target_movement_id` del mismo perfil;
- `CREATE` no tiene movimiento objetivo;
- campos financieros pueden ser nulos mientras el estado sea `OPEN`;
- el conjunto de campos faltantes se calcula segun el tipo, no se duplica como
  texto persistido;
- `completed_movement_id` identifica el resultado de un `CREATE` completado;
- completar o cancelar impide nuevas modificaciones del draft;
- expirar exige revalidar antes de crear o editar un hecho.

Pueden existir varios drafts abiertos. Ninguno intercepta mensajes libres. Se
resuelven exclusivamente por comando, formulario o accion explicita que incluya el
codigo.

### NOTIFICATION_QUEUE_ITEM `NEXT`

Elemento persistente de una cola generica de entregas programadas. El primer tipo
sera `DRAFT_REMINDER`, pero el nombre de la entidad permite agregar alertas de
presupuesto u otras notificaciones sin crear una cola diferente.

Restricciones:

- una notificacion de draft referencia el draft y una identidad de destino;
- `notification_type` define la plantilla y `source_type` el origen funcional;
- `status` es `PENDING`, `SENT`, `CANCELLED` o `FAILED`;
- no almacena monto, descripcion, cuenta o categoria en un payload;
- antes de enviar vuelve a comprobar draft abierto y canal autorizado;
- resolver, cancelar o expirar el draft cancela recordatorios `PENDING`;
- los intentos tienen limite y politica de reintento;
- una clave idempotente puede agregarse en el diseno fisico para evitar envios
  duplicados.

## 7. Clasificacion y aprendizaje

```mermaid
erDiagram
    FINANCIAL_PROFILE o|--o{ CATEGORY : owns_custom
    CATEGORY o|--o{ CATEGORY : parent_of
    CATEGORY ||--o{ CATEGORY_KEYWORD : classifies_with
    FINANCIAL_PROFILE o|--o{ CATEGORY_KEYWORD : scopes
    MOVEMENT ||--o| PENDING_CATEGORIZATION : may_require
    CATEGORY o|--o{ PENDING_CATEGORIZATION : suggested_for
    USER o|--o{ PENDING_CATEGORIZATION : resolved_by
    USER_CHANNEL_IDENTITY o|--o{ PENDING_CATEGORIZATION : resolved_from

    CATEGORY {
        bigint id PK
        bigint financial_profile_id FK
        bigint parent_id FK
        string category_type
        string name
        string description
        boolean system_defined
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    CATEGORY_KEYWORD {
        bigint id PK
        bigint category_id FK
        bigint financial_profile_id FK
        string normalized_keyword
        string source
        boolean active
        timestamp created_at
        timestamp confirmed_at
    }

    PENDING_CATEGORIZATION {
        bigint id PK
        bigint movement_id FK
        bigint suggested_category_id FK
        bigint resolved_by_user_id FK
        bigint resolved_from_identity_id FK
        string suggested_keyword
        decimal confidence
        string status
        timestamp created_at
        timestamp resolved_at
    }
```

### CATEGORY `CORE` y evolucion `NEXT`

Una categoria global tiene `financial_profile_id = null`. Una personalizada
pertenece a un perfil, no directamente al usuario.

Restricciones:

- `category_type` es `INCOME` o `EXPENSE`;
- padre e hija tienen el mismo tipo;
- la primera version permite solo categoria y subcategoria;
- una categoria personalizada solo se usa dentro de su perfil;
- una categoria global puede ser usada por cualquier perfil;
- una categoria desactivada permanece referenciable desde historia;
- nombre normalizado es unico dentro de propietario, tipo y padre.

### CATEGORY_KEYWORD `CORE` y evolucion `NEXT`

Una keyword global es creada por el sistema y tiene `financial_profile_id = null`.
Una keyword aprendida siempre pertenece al perfil que la confirmo, aunque apunte a
una categoria global.

Restricciones:

- la keyword se almacena normalizada;
- `source` distingue `SYSTEM` y `USER_CONFIRMED`;
- una sugerencia de IA no crea una fila;
- una keyword del perfil tiene prioridad sobre una global;
- no se comparte aprendizaje entre perfiles;
- la unicidad se aplica por alcance, keyword normalizada y tipo de categoria.

### PENDING_CATEGORIZATION `CORE` y evolucion `NEXT`

Decision pendiente de un movimiento ya persistido. No es un draft.

Restricciones:

- un movimiento tiene como maximo una categorizacion abierta;
- pertenece al movimiento y no al canal que la origino;
- `confidence` es evidencia informativa y no confirma automaticamente;
- resolver registra usuario y opcionalmente canal;
- la referencia publica del movimiento identifica el pendiente en comandos;
- aceptar o elegir puede crear una keyword del perfil;
- cancelar o corregir no elimina la evidencia.

## 8. Presupuesto por periodo

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o| BUDGET_TEMPLATE : defaults
    FINANCIAL_PROFILE ||--o{ PERIOD_BUDGET : plans
    PERIOD_BUDGET ||--o{ CATEGORY_BUDGET : allocates
    CATEGORY ||--o{ CATEGORY_BUDGET : limits

    BUDGET_TEMPLATE {
        bigint id PK
        bigint financial_profile_id FK
        decimal total_limit
        decimal minimum_savings
        decimal goal_allocation
        timestamp created_at
        timestamp updated_at
    }

    PERIOD_BUDGET {
        bigint id PK
        bigint financial_profile_id FK
        date start_date
        date end_date
        string status
        decimal total_limit
        decimal minimum_savings
        decimal goal_allocation
        timestamp created_at
        timestamp updated_at
        timestamp closed_at
    }

    CATEGORY_BUDGET {
        bigint id PK
        bigint period_budget_id FK
        bigint category_id FK
        decimal limit_amount
        timestamp created_at
        timestamp updated_at
    }
```

### BUDGET_TEMPLATE `NEXT`

Configuracion uno a uno usada para inicializar nuevos presupuestos.

Restricciones:

- `financial_profile_id` es unico;
- montos son nulos o no negativos;
- modificarla nunca cambia periodos existentes;
- no participa directamente en evaluaciones de un periodo que ya tiene
  `PeriodBudget`.

### PERIOD_BUDGET `NEXT`

Presupuesto historico identificado por rango, sin crear inicialmente una entidad
separada `FinancialPeriod`.

Restricciones:

- unico por perfil, fecha inicial y fecha final;
- `start_date <= end_date`;
- los rangos de un perfil no se superponen;
- estado `DRAFT`, `ACTIVE` o `CLOSED`;
- montos son nulos o no negativos;
- `CLOSED` es inmutable;
- exceder limites nunca bloquea movimientos.

### CATEGORY_BUDGET `NEXT`

Restricciones:

- unico por presupuesto y categoria;
- solo acepta categorias `EXPENSE` disponibles para el perfil;
- `limit_amount >= 0`;
- la suma puede ser menor que el total;
- si supera el total se genera advertencia, no rechazo.

## 9. Metas, deuda y tarjetas

Estas entidades son `FUTURE`. Se incluyen para comprobar que el nucleo no impide
su incorporacion, pero no deben crearse junto con el primer ER implementado.

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o{ FINANCIAL_GOAL : defines
    FINANCIAL_GOAL ||--o{ GOAL_ACCOUNT_ALLOCATION : backed_by
    ACCOUNT ||--o{ GOAL_ACCOUNT_ALLOCATION : allocates
    FINANCIAL_GOAL ||--o{ GOAL_CONTRIBUTION : receives
    MOVEMENT ||--o{ GOAL_CONTRIBUTION : contributes
    FINANCIAL_PROFILE ||--o{ FINANCIAL_OBLIGATION : commits
    ACCOUNT o|--o{ FINANCIAL_OBLIGATION : charges_to
    CATEGORY o|--o{ FINANCIAL_OBLIGATION : predicts_as
    ACCOUNT ||--o| CREDIT_ACCOUNT_CONFIG : configures

    FINANCIAL_GOAL {
        bigint id PK
        bigint financial_profile_id FK
        string goal_type
        string name
        decimal target_amount
        date target_date
        string status
        timestamp created_at
        timestamp updated_at
    }

    GOAL_ACCOUNT_ALLOCATION {
        bigint id PK
        bigint financial_goal_id FK
        bigint account_id FK
        decimal allocated_amount
    }

    GOAL_CONTRIBUTION {
        bigint id PK
        bigint financial_goal_id FK
        bigint movement_id FK
        decimal amount
        timestamp created_at
    }

    FINANCIAL_OBLIGATION {
        bigint id PK
        bigint financial_profile_id FK
        bigint account_id FK
        bigint category_id FK
        string obligation_type
        string name
        decimal expected_amount
        string frequency
        date next_due_date
        boolean active
        timestamp created_at
        timestamp updated_at
    }

    CREDIT_ACCOUNT_CONFIG {
        bigint id PK
        bigint account_id FK
        decimal credit_limit
        int statement_day
        int payment_due_day
        timestamp updated_at
    }
```

Reglas futuras importantes:

- una aportacion a meta referencia una transferencia confirmada;
- una transferencia puede distribuirse entre varias metas sin superar su monto;
- cuentas que respaldan varias metas no pueden contar el mismo saldo dos veces;
- obligaciones proyectadas no son gastos realizados;
- pago de principal de tarjeta es transferencia;
- intereses y comisiones son gastos;
- configuracion de credito solo existe para cuentas compatibles.

## 10. Personalizacion y control de IA

Estas entidades son `FUTURE`. No almacenan conversaciones, prompts, imagenes,
audios o respuestas completas.

```mermaid
erDiagram
    FINANCIAL_PROFILE ||--o{ PROFILE_PREFERENCE : configures
    FINANCIAL_PROFILE ||--o{ AI_USAGE_AUDIT : consumes
    USER_CHANNEL_IDENTITY o|--o{ AI_USAGE_AUDIT : invoked_from

    PROFILE_PREFERENCE {
        bigint id PK
        bigint financial_profile_id FK
        string preference_type
        string preference_value
        boolean active
        timestamp confirmed_at
        timestamp created_at
        timestamp updated_at
    }

    AI_USAGE_AUDIT {
        bigint id PK
        bigint financial_profile_id FK
        bigint identity_id FK
        string purpose
        string input_modality
        string provider
        string model
        int input_units
        int output_units
        decimal estimated_cost
        bigint latency_ms
        string status
        string error_code
        timestamp created_at
    }
```

### PROFILE_PREFERENCE `FUTURE`

Guarda solamente preferencias de interaccion confirmadas, por ejemplo estilo de
respuesta o notificaciones.

Restricciones:

- pertenece a un perfil;
- tipo unico por perfil entre preferencias activas;
- el usuario puede consultarla, modificarla y eliminarla;
- no duplica cuentas, metas, presupuestos, keywords o reglas financieras;
- una inferencia de IA no la persiste sin confirmacion explicita.

### AI_USAGE_AUDIT `FUTURE`

Telemetria tecnica para controlar costo, latencia, errores y proveedores.

Restricciones:

- no contiene prompt, respuesta, transcripcion, imagen o audio;
- `purpose` distingue categorizacion, vision, transcripcion, asistente y web;
- las unidades y costo permiten evaluar sostenibilidad;
- el acceso se limita a operacion y seguridad;
- su retencion es menor que la de hechos financieros.

La personalidad base y la lista de herramientas permitidas se versionan como
politica de aplicacion, no como memoria generada por conversaciones.

## 11. Conceptos sin tabla inicial

|Concepto|Motivo para no persistir inicialmente|
|---|---|
|`FinancialPeriod`|El rango se calcula y `PeriodBudget` conserva el contexto historico necesario|
|`FinancialSnapshot`|Se construye desde hechos para una fecha de evaluacion|
|`FinancialRuleResult`|Se recalcula con version de regla; se persiste solo si auditoria lo exige|
|`DerivedTag`|Necesita definir evidencia, confirmacion y retencion|
|Saldo de cuenta|Se deriva de movimientos confirmados y activos|
|Campos faltantes del draft|Se derivan del tipo y de sus valores parciales|
|`MediaSubmission`|Imagen o audio temporal eliminado despues de producir respuesta|
|`AudioTranscript`|Dato temporal que no se incorpora a memoria o auditoria de contenido|
|`MovementCandidate`|Texto sugerido transitorio; no es movimiento ni draft|
|`AssistantConversation`|No se conserva completa como memoria predeterminada|
|`AssistantMessage`|La respuesta no se persiste salvo necesidad futura aprobada|
|Contenido web|Se usa para una respuesta y se trata como fuente no confiable|

No persistir un calculo evita inconsistencias. Si aparece una necesidad real de
auditoria o rendimiento, se agrega un snapshot versionado con fecha y evidencia,
no una columna cacheada sin control.

Imagenes y audios usan memoria o almacenamiento temporal cifrado fuera del modelo
relacional. Si el procesamiento asincrono exige una tabla de jobs, debe aprobarse
como infraestructura operativa y nunca convierte el candidato en hecho financiero.

## 12. Restricciones entre perfiles

Las claves foraneas simples no garantizan por si solas que dos filas pertenezcan al
mismo perfil. Cada caso de uso debe validar propiedad y el diseno fisico debe usar
restricciones compuestas cuando sean razonables.

|Relacion|Invariante|
|---|---|
|Identidad -> perfil activo|Ambos pertenecen al mismo usuario|
|Movimiento -> cuentas|Todas pertenecen al perfil del movimiento|
|Movimiento -> categoria|Global o propiedad del mismo perfil|
|Draft -> movimiento objetivo|Mismo perfil|
|Draft -> cuentas|Mismo perfil|
|ImportBatch -> lineas y cuentas|Mismo perfil del lote|
|Keyword -> categoria|Categoria disponible para el perfil de la keyword|
|CategoryBudget -> categoria|Categoria de gasto global o del mismo perfil|
|Meta -> cuenta|Mismo perfil|
|Obligacion -> cuenta|Mismo perfil|

Nunca se acepta una referencia solo porque su ID existe.

## 13. Identificadores publicos

### Movimiento

`public_code` permite mostrar y editar un movimiento sin exponer su PK.

- longitud inicial: cinco caracteres alfanumericos en mayusculas;
- unico por perfil;
- estable durante toda la vida del movimiento;
- visible en `/movimientos` y `/pendientes`;
- no concede acceso sin identidad y perfil autorizados.

### Draft

`short_code` sigue la decision de cinco letras mayusculas.

- se genera aleatoriamente con reintento ante colision con drafts abiertos;
- la politica de reutilizacion despues de la retencion se decide en el diseno
  fisico;
- solo resuelve drafts `OPEN`;
- nunca aparece como PK o secreto.

### Lote de importacion

`public_code` usa el mismo alfabeto corto para `/importar [codigo], confirmar`.

- es unico por perfil;
- solo un lote `PREVIEW` puede confirmarse;
- no concede acceso sin identidad y perfil autorizados;
- una colision se resuelve antes de responder al usuario.

## 14. Estados y eliminacion

|Entidad|Estados|Politica|
|---|---|---|
|FinancialProfile|activo o inactivo|Desactivar, no eliminar historia|
|Account|activa o inactiva|Desactivar, no eliminar historia|
|Category|activa o inactiva|Desactivar, no cambiar movimientos previos|
|Movement|`ACTIVE`, `VOIDED`|Anular con revision y motivo|
|MovementImportBatch|`PREVIEW`, `COMPLETED`, `CANCELLED`, `EXPIRED`|Retencion operativa limitada|
|MovementImportLine|`VALID`, `INVALID`, `IMPORTED`|No cambia despues de completar el lote|
|MovementDraft|`OPEN`, `COMPLETED`, `CANCELLED`, `EXPIRED`|Retener segun politica|
|NotificationQueueItem|`PENDING`, `SENT`, `CANCELLED`, `FAILED`|Retener evidencia operativa limitada|
|PendingCategorization|`OPEN`, `RESOLVED`, `CANCELLED`|Conservar evidencia|
|PeriodBudget|`DRAFT`, `ACTIVE`, `CLOSED`|Cerrar de forma inmutable|

No se aplican cascadas de borrado desde usuario, perfil, cuenta, categoria o
movimiento. Las cascadas solo se evaluan para datos operativos sin valor financiero
despues de cumplir su retencion.

## 15. Limites transaccionales

### Crear desde draft

```text
validar draft OPEN
  -> validar datos y propiedad
  -> crear Movement
  -> completar MovementDraft
  -> cancelar NotificationQueueItem pendientes
  -> commit
```

### Editar movimiento

```text
leer Movement y version
  -> validar correccion
  -> guardar MovementRevision
  -> actualizar Movement e incrementar version
  -> completar draft UPDATE si existe
  -> cancelar recordatorios
  -> commit
```

### Confirmar importacion

```text
validar lote PREVIEW, ownership e idempotencia
  -> bloquear lote para confirmacion
  -> crear Movement por cada linea VALID
  -> vincular cada linea con su Movement
  -> marcar lineas como IMPORTED
  -> marcar lote como COMPLETED
  -> commit
```

Una linea invalida permanece informativa y no produce un hecho. Si cualquier
creacion valida falla, ninguna linea del lote se importa parcialmente.

### Resolver categoria

```text
validar PendingCategorization OPEN
  -> actualizar Movement
  -> crear CategoryKeyword confirmada si aplica
  -> resolver PendingCategorization
  -> commit
```

Una llamada externa a IA ocurre antes de abrir estas transacciones.

## 16. Diferencias con el modelo actual

|Actual|Objetivo|Motivo|
|---|---|---|
|`FinancialProfile.monthlyBudget`|`BudgetTemplate` y `PeriodBudget`|Conservar historia por periodo|
|`FinancialProfile.savingsFloor`|Plantilla y presupuesto del periodo|Evitar configuracion global mutable|
|`UserChannelIdentity.pendingAction`|Solo onboarding explicito; no representa drafts|Evitar estado conversacional que secuestre mensajes|
|`Account.financialProfile` opcional|Obligatorio|Aislamiento por perfil|
|`Account.creditLimit`|`CreditAccountConfig` futuro|Separar datos exclusivos de credito|
|`Movement.financialProfile` opcional|Obligatorio|Aislamiento por perfil|
|`Movement.account`|Origen y destino explicitos|Soportar ingreso y transferencia sin ambiguedad|
|`MovementType` sin transferencia|Agregar `TRANSFER`|Distinguir movimientos internos|
|`MovementPurpose` obligatorio|Decision pendiente|Puede duplicar perfil y categoria|
|`Movement.fixed` booleano|Dimension `variability`|Evitar mezclar fijo con recurrente|
|`Movement.channel`|Identidad creadora opcional|Auditoria multicanal sin duplicar propiedad|
|Sin referencia publica|`Movement.publicCode`|Comandos seguros y usables|
|Sin revision|`MovementRevision`|Correcciones auditables|
|Categoria propiedad de usuario|Global o propiedad de perfil|Separar finanzas personales y negocio|
|`Category.defaultCategory`|`systemDefined`|Distinguir origen del catalogo de propiedad|
|Categoria sin tipo o padre|Tipo, padre y activa|Ingresos, gastos y subcategorias|
|Keyword sin alcance|Global de sistema o por perfil|No compartir aprendizaje privado|
|Pendiente ligado a identidad|Ligado al movimiento|Resolver desde cualquier canal autorizado|
|Sin draft|`MovementDraft`|Aclarar sin guardar hechos incompletos|
|Sin cola|`NotificationQueueItem`|Recordar y notificar sin bloquear el chat|
|Sin importacion confirmable|`MovementImportBatch` y `MovementImportLine`|Migrar anotaciones sin duplicados ni hechos previos a confirmacion|

## 17. Orden de migracion recomendado

1. Crear referencias publicas, estado y version de movimiento como columnas
   aditivas.
2. Hacer obligatorias las relaciones de perfil despues de limpiar y rellenar datos.
3. Agregar destino y migrar la cuenta actual segun tipo de movimiento.
4. Agregar tipo, jerarquia, propietario y estado a categorias.
5. Agregar alcance y origen a keywords.
6. Desacoplar categorizacion pendiente de la identidad propietaria.
7. Crear lotes y lineas de importacion textual.
8. Crear drafts, revisiones y recordatorios.
9. Crear plantilla y presupuestos por periodo.
10. Copiar presupuesto y ahorro actuales a la plantilla y al periodo activo.
11. Activar restricciones finales solo despues de validar datos migrados.

Cada paso requiere migracion reversible, pruebas de aislamiento y verificacion de
consultas existentes. Metas, obligaciones y credito se migran en fases posteriores.

## 18. Decisiones fisicas pendientes

1. Motor de migraciones y estrategia para el esquema existente.
2. Alfabeto exacto y politica de colisiones para codigos publicos.
3. Tiempo de expiracion de drafts y retencion posterior.
4. Cadencia, maximo de intentos y horario silencioso de recordatorios.
5. Columnas estructuradas o JSON para snapshots de revision.
6. Forma de confirmar correcciones sobre periodos cerrados.
7. Precision monetaria y estrategia de moneda unica o multiple.
8. Restricciones compuestas que se implementaran en base de datos.
9. Si resultados de reglas requieren persistencia para auditoria.
10. Tipos, limites y retencion temporal de imagenes y audios.
11. Proveedores permitidos para vision, transcripcion, asistente y web.
12. Tipos de preferencias que pueden persistirse.
13. Retencion y acceso a telemetria `AI_USAGE_AUDIT`.
14. Condicion que justificaria persistir conversaciones o jobs multimedia.
15. Retencion exacta de lotes completados y ventana de advertencia por hash.

Estas decisiones no cambian las cardinalidades principales y se resuelven antes de
la migracion correspondiente.

## 19. Criterios de aceptacion del ER

El modelo esta listo para pasar a diseno fisico cuando:

- cada entidad habilita un caso de uso aprobado;
- todas las relaciones financieras tienen propietario de perfil identificable;
- las reglas de gasto, ingreso y transferencia no dependen de nulos ambiguos;
- un draft nunca puede entrar en consultas de movimientos;
- una edicion conserva revision y control de concurrencia;
- keywords aprendidas no cruzan perfiles;
- presupuestos cerrados conservan contexto historico;
- imagen y audio no crean filas financieras automaticamente;
- preferencias requieren confirmacion y pueden eliminarse;
- auditoria de IA no conserva contenido financiero;
- tablas futuras pueden omitirse sin romper el nucleo;
- conceptos calculados no se persisten sin una razon comprobada.
