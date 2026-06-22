## 1. Alcance del MVP

Regla de diseño: el MVP **no es** "una versión simple de todo el producto". Es **una porción vertical completa** de una sola capacidad: registrar un movimiento financiero correctamente, de principio a fin, sin atajos que luego tengas que romper.

### Formato de entrada (definición final)

```
monto, cuenta, descripción
```

Reglas:

- **Sin signo o monto positivo normal** → gasto (`EXPENSE`)
- **Con `+` al inicio del monto** → ingreso (`INCOME`)
- Los campos se separan por comas; espacios extra alrededor de cada campo se ignoran (`trim`)
- La cuenta se busca por alias, sin importar mayúsculas/minúsculas

Ejemplos:

```
80, efectivo, despensa en aurrera
225, NU TDC, uber a casa
500, BBVA TDC, festejo en el angel
99, BA, apple music
+12000, BA, ingreso nomina quincenal
```

### Qué SÍ entra en el MVP

1. Un bot de Telegram recibe un mensaje con el formato `monto, cuenta, descripción`.
2. El sistema interpreta: monto, signo (ingreso/gasto), cuenta (por alias), descripción.
3. Si la cuenta no existe para ese usuario, responde con error claro y lista de cuentas válidas — no asume ni falla en silencio.
4. Infiere una categoría automáticamente a partir de palabras clave en la descripción.
5. Calcula a qué **periodo/corte** pertenece (regla configurable, ej. día 15 a día 14).
6. Guarda el movimiento en base de datos, asociado al usuario y a la cuenta correctos.
7. Responde en Telegram confirmando el registro (ej. "Gasto registrado: $80 en Comida, cuenta Efectivo").

### Comandos mínimos

|Comando|Propósito|Qué responde|
|---|---|---|
|`/cuenta nueva NU TDC CREDITO`|Dar de alta una cuenta|Confirmación de la cuenta creada|
|`/cuentas`|Ver gasto acumulado por cuenta en el corte actual|Lista de cuentas con su gasto acumulado del corte (no saldo ni deuda — ver nota abajo)|
|`/gastos`|Ver el detalle crudo de movimientos recientes|Lista de los últimos N movimientos: monto, cuenta, descripción, categoría|
|`/resumen`|Ver totales agregados del corte actual|Total gastado, disponible respecto al presupuesto, desglose por categoría|
|`/ayuda`|Ver el formato de entrada y comandos disponibles|Texto de ayuda estático|

`/gastos` y `/resumen` no son lo mismo: el primero es una lista (detalle), el segundo son números agregados (totales). Si se mezclan en un solo comando, ninguno de los dos cumple bien su propósito.

### Nota importante: no mostrar "deuda" de tarjetas todavía

`accounts` ya soporta `account_type = CREDITO` y `credit_limit`, pero la tabla `account_payments` (pagos hechos a la tarjeta) queda documentada para después, no se implementa en el MVP. Esto significa que, por ahora, **no hay forma de saber cuánto ya pagaste de una tarjeta** — solo cuánto has gastado con ella.

Por eso, en `/cuentas` y `/resumen`, el MVP debe mostrar únicamente **"gasto acumulado en el corte"** para todas las cuentas por igual (efectivo, débito, crédito), sin usar la palabra "deuda" ni intentar calcular cuánto se debe en una tarjeta. Mostrar una cifra de "deuda" sin restar pagos daría un número inflado y poco confiable — es preferible no mostrar el dato hasta tener `account_payments` implementado, en vez de mostrarlo mal.

### Qué NO entra en el MVP (a propósito)

- Dashboards, gráficas, resúmenes visuales.
- Pagos a tarjeta de crédito (`account_payments`) y cálculo de deuda real — ver nota arriba.
- Objetivos financieros y aportes (ahorro con metas) — ver Fase 2.
- WhatsApp u otros canales (pero el diseño los va a soportar sin refactor).
- Gastos fijos recurrentes automáticos, alertas inteligentes — ver Fase 3.
- Análisis de salud financiera (utilización de crédito, ratio deuda/ingreso) — ver Fase 3.
- Panel de administración / UI web.
- Inteligencia artificial / NLP para interpretar mensajes libres — el parser es por formato fijo (comas), no por IA.

Esto no es para limitar tu ambición — es para que la primera porción vertical (Telegram → parseo → cuenta → categoría → guardado → confirmación) quede sólida, y todo lo demás se construya encima sin reescribir esa base.

### Métrica de éxito del MVP

El MVP no se valida por cuántas funciones tiene, sino por una sola pregunta:

> ¿Puedes registrar todos tus gastos durante 30 días seguidos sin abandonar el sistema?

Si la respuesta es sí, el MVP cumplió su propósito — incluso si todavía no tiene dashboard, IA, ni análisis avanzado. Cualquier función que no ayude directamente a responder esa pregunta puede esperar a una fase posterior.

## 2. Diseño de base de datos

### Principios de diseño aplicados

- **Multi-canal desde el día uno**: aunque el MVP solo usa Telegram, el esquema no asume que Telegram es el único canal — para no tener que migrar datos después.
- **Categorías configurables, no hardcodeadas en código**: viven en tabla, con palabras clave asociadas, para que la inferencia mejore sin tocar Java.
- **Periodos calculados, no almacenados** (al menos en el MVP): el "corte 15-14" es una regla de negocio, no un dato fijo — se calcula a partir de la fecha del movimiento y la configuración del usuario.
- **Texto crudo siempre se guarda**: el mensaje original (`raw_input`) se conserva aunque ya esté parseado — es tu red de seguridad si el parser falla o mejora después y quieres reprocesar histórico.
- **Ingresos y gastos viven en la misma tabla** (`movements`), distinguidos por `movement_type` — así el cálculo de saldo por cuenta es una sola suma con signo, no una unión de dos tablas distintas.
- **Nunca se guardan datos sensibles de tarjetas** — solo alias y últimos 4 dígitos, nunca número completo, CVV ni fecha de expiración.

### Tablas

#### `users`

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK, autoincrement||
|`name`|VARCHAR(100)|opcional, puede llenarse después|
|`monthly_budget`|DECIMAL(10,2)|tu regla de $12,000|
|`savings_floor`|DECIMAL(10,2)|tu regla de $30,000 piso de ahorro|
|`period_start_day`|INT|día del corte, ej. 15|
|`created_at`|TIMESTAMP||

#### `user_channel_identities`

Un usuario puede tener varias identidades, una por canal (Telegram, WhatsApp, Web). Evita modificar `users` cuando agregues un canal nuevo.

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`user_id`|BIGINT, FK → users.id||
|`channel`|VARCHAR(20)|TELEGRAM, WHATSAPP, WEB|
|`external_id`|VARCHAR(100)|ej. el chat_id de Telegram|
|`created_at`|TIMESTAMP||

Restricción única: (channel, external_id).

#### `accounts`

Representa cuentas y tarjetas — sin datos sensibles, solo lo necesario para identificarlas y calcular salud financiera.

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`user_id`|BIGINT, FK → users.id||
|`alias`|VARCHAR(50)|nombre libre, ej. "NU TDC", "BBVA TDC", "Efectivo"|
|`account_type`|VARCHAR(20)|EFECTIVO, DEBITO, AHORRO, NOMINA, CREDITO|
|`last_four_digits`|VARCHAR(4), NULLABLE|nunca el número completo|
|`credit_limit`|DECIMAL(10,2), NULLABLE|solo si account_type = CREDITO|
|`is_active`|BOOLEAN||
|`created_at`|TIMESTAMP||

Restricción única: (user_id, alias) insensible a mayúsculas — evita alias duplicados como "BA" y "ba" para el mismo usuario.

Nota: el saldo de una cuenta no se guarda como columna fija — se calcula a partir de `movements`. Esto evita que el saldo se desincronice de los movimientos reales.

#### `account_payments`

Pagos hechos a una cuenta de crédito (reducen la deuda). Necesario porque un pago a la tarjeta no es un "movimiento" normal de gasto/ingreso — es una transferencia de una cuenta a otra (ej. de "Nómina" a "NU TDC").

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`account_id`|BIGINT, FK → accounts.id|cuenta de crédito que recibe el pago|
|`source_account_id`|BIGINT, FK → accounts.id, NULLABLE|de dónde salió el dinero, si se registró|
|`amount`|DECIMAL(10,2)||
|`payment_date`|DATE||

#### `categories`

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`name`|VARCHAR(50)|"Comida", "Transporte", "Profesional", etc.|
|`is_default`|BOOLEAN|precargada por el sistema o creada por el usuario|
|`user_id`|BIGINT, FK → users.id, NULLABLE|NULL = categoría global; con valor = personalizada|

#### `category_keywords`

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`category_id`|BIGINT, FK → categories.id||
|`keyword`|VARCHAR(50)|ej. "oxxo", "uber", "chatgpt"|

#### `movements` (antes "expenses" — ahora cubre ingresos y gastos)

|Columna|Tipo|Notas|
|---|---|---|
|`id`|BIGINT, PK||
|`user_id`|BIGINT, FK → users.id||
|`account_id`|BIGINT, FK → accounts.id|obligatorio — de qué cuenta salió/entró el dinero|
|`category_id`|BIGINT, FK → categories.id, NULLABLE|puede quedar sin categoría si el parser no infiere nada|
|`movement_type`|VARCHAR(10)|INCOME o EXPENSE|
|`amount`|DECIMAL(10,2)|siempre positivo; el signo lo da movement_type, no el número|
|`description`|VARCHAR(255)|texto ya limpio, ej. "Despensa en Aurrera"|
|`raw_input`|VARCHAR(500)|el mensaje original tal cual llegó|
|`movement_date`|DATE|fecha del movimiento|
|`movement_purpose`|VARCHAR(20)|PERSONAL, PROFESIONAL, EMPRENDIMIENTO, FAMILIAR, EMERGENCIA|
|`is_fixed`|BOOLEAN|marca si es un gasto recurrente fijo|
|`channel`|VARCHAR(20)|TELEGRAM, WHATSAPP, WEB|
|`created_at`|TIMESTAMP||

### Cálculo de saldo por cuenta (sin columna redundante)

```sql
SELECT
  SUM(CASE WHEN movement_type = 'INCOME' THEN amount ELSE 0 END)
  - SUM(CASE WHEN movement_type = 'EXPENSE' THEN amount ELSE 0 END)
  - COALESCE((SELECT SUM(amount) FROM account_payments WHERE account_id = :id), 0)
AS balance
FROM movements
WHERE account_id = :id;
```

Para cuentas de crédito, la "deuda actual" es la inversa: gastos acumulados menos pagos hechos.

### Diagrama de relaciones (texto)

```
users (1) ──< (N) user_channel_identities
users (1) ──< (N) accounts
users (1) ──< (N) categories        [si es custom del usuario]
users (1) ──< (N) movements

accounts (1) ──< (N) movements
accounts (1) ──< (N) account_payments

categories (1) ──< (N) category_keywords
categories (1) ──< (N) movements
```

### Tablas que NO se crean en el MVP (documentadas para fases futuras)

- `financial_goals` y `goal_contributions` — Fase 2, objetivos de ahorro.
- `fixed_expense_templates` — Fase 3, gastos fijos automáticos.
- `period_snapshots` — opcional, para congelar cortes cerrados y acelerar reportes históricos.

## 3. Arquitectura y flujo (preparado para escalar canales)

### El problema de diseño central

Si conectas la lógica de "parsear, categorizar y guardar" directamente dentro del controlador que recibe el webhook de Telegram, el día que agregues WhatsApp vas a duplicar toda esa lógica en un segundo controlador.

### La solución: separar "canal de entrada" de "lógica de negocio"

```
Telegram Webhook  ──┐
                     ├──>  IncomingMessageDTO  ──>  MessageIngestionService  ──> MovementService ──> DB
WhatsApp Webhook  ──┘            (canal-agnóstico)         (parseo + cuenta + categoría)   (persistencia)
       (futuro)
```

Cada canal solo traduce su formato propio a un DTO genérico. Todo lo que pasa después (parsear, resolver cuenta, inferir categoría, calcular periodo, guardar) no sabe ni le importa de qué canal vino el mensaje.

### Capas del proyecto Spring Boot

```
controller/
  TelegramWebhookController.java     <- específico de Telegram, traduce su JSON a DTO
  (futuro) WhatsAppWebhookController.java

dto/
  IncomingMessageDTO.java            <- { channel, externalUserId, rawText }
  MovementResultDTO.java             <- { amount, type, category, account, confirmationMessage }

service/
  MessageIngestionService.java       <- orquesta: encuentra/crea usuario, llama al parser, guarda
  MovementParserService.java         <- extrae monto, signo, alias de cuenta, descripción del texto crudo
  AccountResolverService.java        <- matchea el alias escrito contra accounts.alias del usuario
  CategoryInferenceService.java      <- busca keyword match en category_keywords
  MovementService.java               <- lógica de negocio + transacción de guardado
  PeriodCalculatorService.java       <- dado una fecha + period_start_day, calcula a qué corte pertenece

entity/
  User.java
  UserChannelIdentity.java
  Account.java
  AccountPayment.java
  Category.java
  CategoryKeyword.java
  Movement.java

repository/
  UserRepository.java
  AccountRepository.java
  MovementRepository.java
  CategoryRepository.java
  CategoryKeywordRepository.java
```

### Flujo paso a paso (caso Telegram, MVP)

1. Telegram envía un POST al webhook con el JSON del mensaje.
2. `TelegramWebhookController` extrae chat_id y text, construye un `IncomingMessageDTO`.
3. Llama a `messageIngestionService.process(dto)` — a partir de aquí, nada sabe que esto vino de Telegram.
4. `MessageIngestionService`:
    - Busca o crea el `User` vía `user_channel_identities`.
    - Llama a `MovementParserService.parse(rawText)` -> separa por comas, detecta signo +, extrae { amount, accountAlias, description }.
    - Llama a `AccountResolverService.resolve(user, accountAlias)` -> busca match en accounts. Si no encuentra, lanza una excepción de negocio con la lista de cuentas válidas del usuario.
    - Llama a `CategoryInferenceService.infer(description)` -> busca coincidencias en category_keywords.
    - Construye la entidad `Movement` y llama a `MovementService.save(movement)`.
5. `MovementService.save()` persiste con `@Transactional`.
6. El resultado regresa como `MovementResultDTO` hasta el controlador de Telegram, que responde el mensaje de confirmación (o de error, con las cuentas disponibles, si la cuenta no fue reconocida).

### Validaciones del parser (casos cubiertos)

|Caso de entrada|Comportamiento esperado|
|---|---|
|`80, efectivo, despensa`|gasto normal|
|`+12000, BA, ingreso nomina`|ingreso|
|`ochenta, efectivo, despensa`|monto no numérico -> error claro|
|`80, efectivo`|faltan campos -> mensaje con formato esperado|
|`80,efectivo,despensa` (sin espacios)|debe funcionar igual|
|`80, Efectivo , despensa` (espacios extra)|debe funcionar igual (trim)|
|`80, cuenta_inexistente, despensa`|responder cuáles cuentas existen|

### Por qué este diseño escala bien

- Agregar WhatsApp = nuevo controlador que traduce a IncomingMessageDTO y llama al mismo MessageIngestionService. Cero cambios en parseo, cuentas, categorización o persistencia.
- Agregar análisis complejo = nuevos servicios (ReportService, FinancialHealthService) que leen de MovementRepository y AccountRepository — no tocan el flujo de ingestión.
- Agregar objetivos (Fase 2) = nuevas tablas + un nuevo tipo de movimiento (GOAL_CONTRIBUTION), sin modificar el flujo de ingresos/gastos ya construido.
- Agregar panel UI/UX = controladores REST que expongan los mismos servicios que ya existen.

### Dónde aplican las clases que ya viste

- **Transacciones**: `MovementService.save()` con `@Transactional`. Se vuelve crítico en cuanto un solo registro implique más de un paso — ej. un pago a tarjeta (account_payments) que en el futuro también actualice un campo cacheado de saldo: ambos pasos deben ir en la misma transacción.
- **JPA**: cada tabla se mapea a una entidad (`@Entity`, `@Id`, `@ManyToOne` para Movement.account, Movement.category, `@OneToMany` para User.accounts).
- **Pool de conexiones**: justificado de verdad aquí — múltiples usuarios escribiendo al bot simultáneamente. Spring Boot ya trae HikariCP integrado.

## 4. Hoja de ruta por fases

|Fase|Incluye|
|---|---|
|MVP (actual)|Registro con signo (+/sin signo), cuentas por alias (sin cálculo de deuda), categorías por keyword, comandos `/cuenta`, `/cuentas`, `/gastos`, `/resumen`, `/ayuda`, multi-canal a nivel de diseño|
|Fase 2|`account_payments` (pagos a tarjeta, habilita cálculo real de deuda), objetivos financieros (financial_goals, goal_contributions), tipo de movimiento GOAL_CONTRIBUTION|
|Fase 3|Gastos fijos recurrentes automáticos (fixed_expense_templates + job programado), análisis de salud financiera (utilización de crédito, ratio deuda/ingreso, cobertura de fondo de emergencia) — depende de Fase 2|
|Fase 4|Dashboards, configuración desde UI web, soporte WhatsApp|

Métrica de validación del MVP antes de avanzar a Fase 2: usar el sistema de forma consistente durante 30 días sin abandonarlo.

### Nota sobre objetivos financieros (Fase 2, no MVP)

Un aporte a un objetivo (ej. "+10000, BA, objetivo moto") no es un ingreso ni un gasto — es dinero que cambia de "disponible" a "apartado", no que entra ni sale del sistema. Por eso necesita su propio movement_type (GOAL_CONTRIBUTION) en vez de reusar EXPENSE, y una tabla financial_goals separada con target_amount y current_amount. La creación del objetivo en sí (/meta moto 30000) debe ser un comando explícito, no inferido del texto libre — crear algo nuevo es una acción distinta a registrar un movimiento sobre algo que ya existe.

## 5. Siguiente paso recomendado

Orden sugerido para implementar el MVP:

1. Entidades JPA: User, UserChannelIdentity, Account, Category, CategoryKeyword, Movement.
2. Repositorios Spring Data JPA (interfaces, sin lógica).
3. MovementParserService — probarlo aislado con pruebas simples, sin Telegram todavía (ej. pasarle "80, efectivo, despensa" y verificar que extrae bien monto, cuenta y descripción).
4. AccountResolverService con cuentas de prueba precargadas.
5. CategoryInferenceService con datos de prueba en category_keywords.
6. MessageIngestionService + MovementService, probados con un controlador REST temporal (sin Telegram aún) para validar que todo el flujo guarda bien en base de datos.
7. Hasta el final: conectar el webhook real de Telegram — porque a esas alturas, toda la lógica de negocio ya está probada y funcionando, y conectar Telegram es solo "pegar el último cable".

Este orden evita el error común de empezar por la integración externa (Telegram) antes de tener la lógica de negocio sólida — si algo falla, sabrás si es tu parser, tu base de datos, o la API de Telegram.