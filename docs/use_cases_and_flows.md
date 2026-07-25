# Casos de uso y flujos de Quantum Ledger

## 1. Proposito

Este documento es la fuente canonica del comportamiento operativo de Quantum
Ledger. Define como interactuan usuarios, canales, casos de uso, IA y persistencia.

Documentos relacionados:

- [`conceptual_model.md`](conceptual_model.md): principios, lenguaje y reglas del
  producto;
- [`entity_relationship_model.md`](entity_relationship_model.md): entidades,
  cardinalidades y restricciones de persistencia.

Si un diagrama de este documento contradice una regla financiera del modelo
conceptual, primero se corrige la contradiccion antes de implementar.

## 2. Actores

|Actor|Responsabilidad|
|---|---|
|Usuario|Registra, consulta y corrige sus finanzas|
|Usuario web|Autoriza canales y administra acceso futuro|
|Canal|Traduce texto, comandos, imagenes y audios a entradas internas|
|Sistema|Ejecuta reglas, recordatorios y evaluaciones deterministas|
|Proveedor de IA|Sugiere o extrae dentro de una solicitud acotada|
|Fuente web|Aporta informacion externa no confiable y limitada|

Un actor externo nunca recibe acceso directo a repositories o entidades JPA.

## 3. Reglas transversales

1. Toda operacion valida usuario, canal y perfil.
2. El perfil activo es el alcance predeterminado.
3. Un comando o referencia corta no sustituye autorizacion.
4. La IA no decide automaticamente tipo de movimiento ni crea hechos financieros.
5. Un movimiento claro puede guardarse con categoria pendiente.
6. Un movimiento incompleto produce draft solo desde el flujo textual.
7. Imagenes y audios producen texto sugerido, nunca movimientos o drafts.
8. El asistente consulta mediante herramientas permitidas y confirma mutaciones.
9. Una correccion conserva revision; una anulacion no borra.
10. Datos sensibles no aparecen en logs, busquedas web o notificaciones.
11. Un lote multilinea requiere vista previa y confirmacion antes de crear hechos.
12. Una compra con TDC es gasto; pagar la TDC desde otra cuenta es transferencia.

## 4. Resolucion universal de entrada

```mermaid
flowchart TD
    Input[Entrada autorizada]
    Input --> Empty{Vacia?}
    Empty -->|Si| EmptyReply[Responder entrada vacia]
    Empty -->|No| Command{Comando?}
    Command -->|Conocido| CommandUseCase[Ejecutar caso de uso]
    Command -->|Desconocido| CommandHelp[Mostrar ayuda]
    Command -->|No| Modality{Modalidad}

    Modality -->|Imagen| ImageFlow[UC-22 sugerir texto]
    Modality -->|Audio| AudioFlow[UC-23 sugerir texto]
    Modality -->|Texto| MultiLine{Varias lineas financieras?}
    MultiLine -->|Si| ImportPreview[UC-27 crear vista previa]
    MultiLine -->|No| MovementLike{Parece movimiento?}

    MovementLike -->|Si| MovementInput[Validar entrada financiera]
    MovementLike -->|Ambiguo| Clarify[Preguntar registrar o consultar]
    MovementLike -->|No| FinancialTopic{Tema financiero?}

    FinancialTopic -->|Si| Assistant[UC-24 asistente financiero]
    FinancialTopic -->|No| ScopeReply[Indicar limite de alcance]

    MovementInput --> Complete{Datos minimos completos?}
    Complete -->|Si| CreateMovement[Registrar movimiento]
    Complete -->|No| CreateDraft[Crear draft textual]
```

Prioridad:

1. comandos y referencias explicitas;
2. patrones deterministas de movimiento;
3. aclaracion de intencion;
4. asistente financiero;
5. respuesta fuera de alcance.

No se envia todo texto a IA antes de aplicar reglas deterministas. Esto reduce
costo, latencia y exposicion de datos.

## 5. Catalogo de casos de uso

|ID|Caso de uso|Actor|Fase|
|---|---|---|---|
|UC-01|Iniciar o validar canal|Usuario|Base|
|UC-02|Autorizar y vincular canal|Usuario web|Plataforma|
|UC-03|Seleccionar perfil|Usuario|Base|
|UC-04|Configurar perfil|Usuario|Base|
|UC-05|Administrar cuentas|Usuario|Base|
|UC-06|Registrar gasto|Usuario|MVP|
|UC-07|Registrar ingreso|Usuario|Base 5|
|UC-08|Registrar transferencia|Usuario|MVP para importacion|
|UC-09|Resolver categoria por keyword|Sistema|MVP|
|UC-10|Sugerir categoria con IA|Sistema|Base 3|
|UC-11|Aprender keyword confirmada|Sistema|Base 3|
|UC-12|Resolver categorizacion pendiente|Usuario|Base 3|
|UC-13|Listar movimientos|Usuario|MVP|
|UC-14|Consultar resumen|Usuario|MVP|
|UC-15|Calcular periodo|Sistema|MVP|
|UC-16|Configurar presupuesto del periodo|Usuario|Finanzas 2|
|UC-17|Evaluar periodo financiero|Sistema|Finanzas 3|
|UC-18|Consultar estado financiero|Usuario|Finanzas 3|
|UC-19|Gestionar capturas pendientes|Usuario|Base 2|
|UC-20|Editar o anular movimiento|Usuario|Base 2|
|UC-21|Notificar capturas pendientes|Sistema|Base 2|
|UC-22|Sugerir movimiento desde imagen|Usuario|Futuro 1|
|UC-23|Sugerir movimiento desde audio|Usuario|Futuro 1|
|UC-24|Conversar con asistente financiero|Usuario|Futuro 2|
|UC-25|Investigar informacion financiera en web|Sistema|Futuro 3|
|UC-26|Gestionar preferencias y privacidad|Usuario|Futuro 2|
|UC-27|Importar movimientos desde texto multilinea|Usuario|MVP|

## 6. Identidad, perfil y cuentas

### UC-01 Iniciar o validar canal

**Precondicion:** el canal entrega un identificador externo confiable.

**Flujo MVP:**

1. Buscar identidad por canal e identificador.
2. Si existe, validar estado y recuperar usuario.
3. Si no existe, crear onboarding temporal permitido por el MVP.
4. Recuperar o solicitar perfil activo.
5. Responder con bienvenida y siguiente accion.

**Direccion futura:** `/start` valida un canal previamente autorizado por UC-02.

### UC-02 Autorizar y vincular canal

1. Usuario autenticado en web solicita vinculacion.
2. Sistema genera token temporal de un solo uso.
3. Usuario presenta token desde el canal.
4. Sistema vincula identidad al usuario.
5. Usuario selecciona perfil activo.

El identificador externo no funciona como credencial principal.

### UC-03 Seleccionar perfil

1. Listar perfiles activos del usuario.
2. Usuario selecciona uno.
3. Validar propiedad.
4. Actualizar perfil activo de la identidad.

Cambiar perfil no mueve cuentas, drafts o movimientos.

### UC-04 Configurar perfil

Configura nombre, inicio del periodo y valores predeterminados. Presupuesto y ahorro
se guardan como plantilla para periodos futuros, no como historia mutable.

### UC-05 Administrar cuentas

Permite crear, listar y desactivar cuentas.

Reglas:

- alias normalizado unico por perfil;
- no se guardan credenciales o numeros completos;
- una cuenta inactiva conserva historia;
- una cuenta de otro perfil nunca puede seleccionarse.

## 7. Registro textual de movimientos

### Formatos iniciales

```text
monto, cuenta, descripcion
fecha, monto, cuenta, descripcion
monto, origen -> destino, descripcion
fecha, monto, origen -> destino, descripcion
```

Ingreso y transferencia requieren una sintaxis que haga explicito su tipo. La IA
no deduce si una entrada es ingreso, gasto o transferencia.

### UC-06 Registrar gasto

```mermaid
sequenceDiagram
    actor U as Usuario
    participant R as Resolver de intencion
    participant I as MovementInputService
    participant C as CreateMovementUseCase
    participant K as ResolveCategoryUseCase
    participant D as Persistencia

    U->>R: 108, Nu, boletos de cine
    R->>I: candidato de movimiento
    I->>I: validar fecha, monto, cuenta y descripcion
    alt datos completos
        I->>C: input validado
        C->>K: resolver categoria
        K-->>C: confirmada o pendiente
        C->>D: guardar hecho
        D-->>C: movimiento M4K2Q
        C-->>U: confirmacion breve
    else dato esencial faltante
        I->>D: crear draft CREATE
        D-->>I: codigo QWERT
        I-->>U: comando /pendiente listo
    end
```

Antes de responder, el sistema puede recordar capturas abiertas sin bloquear el
nuevo registro.

### UC-07 Registrar ingreso

Usa el mismo pipeline, con estas diferencias:

- tipo `INCOME` explicito;
- cuenta destino obligatoria;
- categoria compatible con ingreso;
- naturaleza puede permanecer `UNKNOWN`;
- suma a ingresos realizados solo despues de persistir.

### UC-08 Registrar transferencia

Requiere monto, origen y destino diferentes dentro del perfil.

```mermaid
sequenceDiagram
    actor U as Usuario
    participant I as MovementInputService
    participant T as CreateTransferUseCase
    participant A as AccountService
    participant M as MovementService

    U->>I: transferencia, 1000, Nu, Ahorro, ahorro mensual
    I->>T: datos validados
    T->>A: resolver origen y destino
    A-->>T: cuentas del mismo perfil
    T->>T: validar diferentes
    T->>M: persistir TRANSFER
    M-->>U: transferencia registrada
```

No tiene categoria y no suma a ingresos o gastos.

Una compra con tarjeta de credito usa la tarjeta como cuenta origen de un
`EXPENSE`. El pago posterior desde banco hacia la tarjeta usa `TRANSFER`, por lo
que no duplica el gasto.

### UC-27 Importar movimientos desde texto multilinea

```mermaid
sequenceDiagram
    actor U as Usuario
    participant R as Resolver de intencion
    participant B as ImportMovementBatchUseCase
    participant D as Persistencia temporal
    participant C as ConfirmMovementBatchUseCase
    participant M as Casos de uso de movimiento

    U->>R: bloque con gastos y transferencias
    R->>B: lineas no vacias
    B->>B: validar cada linea por separado
    B->>D: guardar lote PREVIEW y resultados
    D-->>U: codigo L4T2Q, conteos y errores
    U->>C: /importar L4T2Q, confirmar
    C->>D: validar ownership, estado e idempotencia
    loop cada linea valida
        C->>M: crear gasto o transferencia
    end
    C->>D: completar lote y vincular movimientos
    C-->>U: importados, pendientes y rechazados
```

Reglas:

- cada linea se interpreta de forma independiente;
- lineas vacias se ignoran y lineas invalidas se reportan con su numero;
- la vista previa no crea `Movement` ni afecta resumenes;
- confirmar crea todas las lineas validas dentro de una transaccion;
- las lineas invalidas nunca se persisten como movimientos;
- la confirmacion repetida devuelve el resultado existente;
- el evento externo del canal es la clave principal de idempotencia;
- un hash normalizado advierte sobre bloques recientes repetidos;
- la importacion usa keywords deterministas; IA por linea no es requisito;
- compras TDC son gastos y pagos `banco -> TDC` son transferencias;
- no incluye CSV, estados de cuenta, archivos ni sincronizacion bancaria.

## 8. Categorizacion

### UC-09 Resolver por keyword

1. Normalizar descripcion.
2. Buscar keyword del perfil.
3. Si no existe, buscar keyword global.
4. Validar tipo y categoria activa.
5. Devolver categoria determinista o delegar a UC-10.

### UC-10 Sugerir categoria con IA

La IA recibe descripcion, monto, alias y catalogo minimo permitido. Devuelve
`categoryId`, keyword y confianza estructurados.

Toda salida queda pendiente. Confianza alta no confirma ni aprende.

### UC-11 Aprender keyword

Solo se ejecuta despues de aceptar una sugerencia o elegir categoria manualmente.
La keyword aprendida pertenece al perfil.

### UC-12 Resolver categorizacion pendiente

```text
/categoria M4K2Q, aceptar
/categoria M4K2Q, elegir, Salud
/categoria M4K2Q, sugerir, consulta medica de urgencia
```

El movimiento ya existe y participa en totales. Resolver categoria actualiza
movimiento, keyword confirmada si aplica y pendiente en una transaccion.

## 9. Consulta y analisis

### UC-13 Listar movimientos

Por defecto devuelve los ultimos 10 del perfil. Cada fila muestra referencia
publica, estado, tipo, fecha, monto, cuentas, descripcion y categoria.

### UC-14 Consultar resumen

1. Ejecutar UC-15.
2. Consultar movimientos activos en rango.
3. Separar ingresos, gastos y transferencias.
4. Agrupar categorias.
5. Recuperar presupuesto del periodo.
6. Ejecutar UC-17 cuando este disponible.

### UC-15 Calcular periodo

Recibe fecha de referencia e inicio configurado. Devuelve fechas inicial y final.
Los movimientos no guardan un periodo duplicado.

### UC-16 Configurar presupuesto

Configura limite total, ahorro minimo, fondo para objetivos y limites por
categoria. Afecta solo el periodo seleccionado.

### UC-17 Evaluar periodo

Construye una fotografia inmutable y ejecuta reglas explicitas sin modificar
hechos. Devuelve resultados evaluados, no aplicables o con datos insuficientes.

### UC-18 Consultar estado financiero

Ordena evaluaciones por severidad y muestra hechos, explicacion y recomendacion.
No presenta una recomendacion como instruccion obligatoria.

## 10. Capturas pendientes

### UC-19 Gestionar capturas

```text
/pendientes
/pendiente QWERT, cuenta, Nu
/pendiente QWERT, cancelar
```

```mermaid
sequenceDiagram
    actor U as Usuario
    participant P as PendingCommand
    participant D as MovementDraftUseCase
    participant M as MovementUseCase
    participant N as NotificationQueue

    U->>P: /pendiente QWERT, cuenta, Nu
    P->>D: complete(profile, QWERT, cuenta, Nu)
    D->>D: validar ownership y campos
    alt draft completo CREATE
        D->>M: crear movimiento
        M-->>D: referencia publica
        D->>N: cancelar notificaciones
        D-->>U: movimiento registrado
    else faltan datos
        D-->>U: siguiente comando listo
    end
```

`/pendientes` separa capturas incompletas de movimientos con categoria pendiente.
Los mensajes libres no completan drafts implicitamente.

## 11. Correcciones y anulaciones

### UC-20 Editar o anular movimiento

```text
/movimiento M4K2Q, monto, 180
/movimiento M4K2Q, descripcion, boletos y palomitas
/movimiento M4K2Q, anular, registro duplicado
```

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as MovementCommand
    participant E as EditMovementUseCase
    participant R as RevisionService
    participant M as MovementService

    U->>C: editar referencia publica
    C->>E: cambio solicitado
    E->>M: leer movimiento y version
    M-->>E: hecho actual
    E->>E: validar propiedad e impacto
    E->>R: guardar snapshot anterior
    E->>M: aplicar cambio e incrementar version
    E-->>U: antes y ahora
```

Una correccion estructural incompleta crea draft `UPDATE`; el hecho original sigue
activo hasta completar. Un periodo cerrado requiere confirmacion adicional.

Anular guarda revision, cambia a `VOIDED` y excluye de calculos. No borra.

## 12. Notificaciones

### UC-21 Notificar capturas

1. Tomar elemento `PENDING` cuya fecha haya llegado.
2. Validar draft abierto e identidad autorizada.
3. Enviar mensaje sin detalles financieros.
4. Marcar resultado e intentos.
5. Reprogramar dentro de limites.

La cola es generica para futuras alertas. Completar, cancelar o expirar el draft
cancela notificaciones asociadas.

## 13. Imagenes y audio

### UC-22 Sugerir desde imagen

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as Canal
    participant V as MediaValidation
    participant X as FinancialExtractionUseCase
    participant AI as AiService
    participant Q as MovementQuery

    U->>C: foto de ticket o captura de pago
    C->>V: archivo temporal
    V->>V: validar tipo, tamano y metadatos
    V->>X: contenido minimo
    X->>AI: extraer candidato estructurado
    AI-->>X: fecha, monto, comercio, descripcion
    X->>Q: buscar duplicado probable
    Q-->>X: coincidencia o ausencia
    X-->>C: texto canonico sugerido
    C-->>U: linea lista para copiar y editar
    X->>X: eliminar temporal
```

Salida:

```text
Texto sugerido para registrar:

108, [cuenta], boletos de cine
```

No llama a `CreateMovementUseCase` ni `MovementDraftUseCase`.

### UC-23 Sugerir desde audio

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as Canal
    participant V as MediaValidation
    participant T as TranscriptionService
    participant X as FinancialExtractionUseCase

    U->>C: audio financiero
    C->>V: archivo temporal
    V->>T: audio validado
    T-->>X: transcripcion temporal
    X-->>C: texto canonico sugerido
    C-->>U: linea lista para copiar y editar
    X->>X: eliminar audio y transcripcion
```

No se crea huella de voz, movimiento, draft o memoria.

### Alternativas multimodales

|Situacion|Respuesta|
|---|---|
|Archivo invalido|Explicar formatos y limites|
|Contenido ilegible|Pedir otra imagen o texto manual|
|Faltan datos|Usar placeholders editables|
|Tipo ambiguo|No inferir; indicar placeholder o pregunta|
|Duplicado probable|Advertir y mostrar referencia existente|
|Proveedor no disponible|Ofrecer formato textual sin persistir|

## 14. Asistente financiero

### UC-24 Conversar con asistente

```mermaid
sequenceDiagram
    actor U as Usuario
    participant R as Resolver de intencion
    participant A as FinancialAssistantUseCase
    participant P as AssistantPolicy
    participant T as Herramientas permitidas
    participant W as WebResearchUseCase

    U->>R: Como voy con mi presupuesto?
    R->>A: intencion financiera conversacional
    A->>P: validar alcance y herramientas
    P-->>A: herramientas de solo lectura
    A->>T: consultar perfil activo
    T-->>A: datos minimos y resultados
    opt informacion externa actual necesaria
        A->>W: consulta despersonalizada
        W-->>A: fuentes y fechas
    end
    A-->>U: hechos, explicacion y recomendacion
```

Personalidad:

- asistente financiero cercano, claro y profesional;
- evita juicio, presion o dramatizacion;
- explica cifras y limitaciones;
- ofrece acciones concretas sin presentarlas como obligatorias;
- reconoce incertidumbre y datos faltantes;
- rechaza temas ajenos a finanzas personales.

El asistente no tiene acceso SQL libre. Cada herramienta corresponde a un caso de
uso con autorizacion, validacion y respuesta estructurada.

### Mutaciones desde conversacion

El asistente puede preparar una propuesta, pero debe mostrar exactamente que
cambiara y solicitar confirmacion. La confirmacion delega al caso de uso normal; la
IA nunca escribe directamente.

## 15. Web y preferencias

### UC-25 Investigar en web

La busqueda esta desactivada por defecto y solo recibe una consulta sin datos del
usuario. Fuentes externas no pueden modificar instrucciones o herramientas.

La respuesta distingue:

```text
Datos registrados por ti
Calculos de Quantum Ledger
Informacion externa con fuente y fecha
Recomendacion del asistente
```

### UC-26 Gestionar preferencias y privacidad

Permite consultar, confirmar, editar y eliminar preferencias. Tambien permite
desactivar:

- procesamiento de imagen y audio;
- preferencias persistentes;
- busqueda web;
- capacidades futuras de IA.

Conversaciones completas no se guardan como memoria. Keywords, presupuestos, metas
y cuentas siguen siendo datos de dominio administrados por sus propios casos.

## 16. Contrato de respuesta

Toda respuesta operativa debe ser:

- breve en la primera pantalla;
- explicita sobre lo entendido;
- clara sobre lo que falta;
- accionable mediante comando listo para copiar;
- honesta sobre persistencia y estado;
- consistente entre Telegram, web y app.

Ejemplo incompleto:

```text
Entendi:
Monto: $108
Descripcion: Boletos de cine

Falta la cuenta.

/pendiente QWERT, cuenta, [alias]
```

Ejemplo multimodal:

```text
Encontre un posible gasto de $108 en cine.
No guarde ningun movimiento.

108, [cuenta], boletos de cine
```

## 17. Errores y degradacion

|Falla|Comportamiento|
|---|---|
|Base de datos|No confirmar una escritura sin commit|
|IA de categoria|Guardar movimiento con categoria pendiente|
|Vision o transcripcion|No guardar nada; ofrecer texto manual|
|Asistente|Responder indisponibilidad sin afectar comandos|
|Busqueda web|Responder con datos internos o declarar limitacion|
|Notificacion|Reintentar con limite sin duplicar|
|Referencia ajena|Responder no encontrada sin revelar existencia|
|Conflicto de version|Mostrar version actual y pedir reintento|

El registro textual determinista debe seguir disponible cuando fallen capacidades
futuras de IA.

## 18. Seguridad por flujo

|Flujo|Controles minimos|
|---|---|
|Comando|Identidad, perfil y ownership|
|Texto libre|Limites de tamano, normalizacion y routing determinista|
|Imagen|Tipo real, tamano, metadatos, malware y retencion|
|Audio|Tipo real, duracion, transcripcion temporal y sin biometria|
|Asistente|Herramientas permitidas, minimo contexto y sin SQL libre|
|Web|Consulta despersonalizada, allowlist y defensa contra instrucciones|
|Notificacion|Canal autorizado, idempotencia y sin detalles sensibles|
|Edicion|Ownership, revision, version y confirmacion historica|

## 19. Trazabilidad

|Casos|Lee|Escribe|
|---|---|---|
|UC-01 a UC-03|User, Identity, Profile|Identity y perfil activo|
|UC-04|Profile, BudgetTemplate|Profile y plantilla|
|UC-05|Account|Account|
|UC-06 a UC-08|Profile, Account, Category|Movement, PendingCategorization o Draft|
|UC-09 a UC-12|Category, Keyword, Pending|Movement, Keyword y Pending|
|UC-13 a UC-18|Movement, Budget y contexto|Presupuesto en UC-16; resto lectura|
|UC-19|Draft, Account, Movement|Draft, Movement y NotificationQueueItem|
|UC-20|Movement, Draft|MovementRevision, Movement y Draft|
|UC-21|Draft, Identity, Queue|NotificationQueueItem|
|UC-22 y UC-23|Archivo temporal y movimientos similares|Solo telemetria tecnica futura|
|UC-24|Herramientas financieras permitidas|Ninguna sin confirmacion delegada|
|UC-25|Fuentes permitidas|Solo telemetria tecnica futura|
|UC-26|ProfilePreference|ProfilePreference|
|UC-27|Profile, Account, texto multilinea|ImportBatch, ImportLine y Movement al confirmar|

## 20. Limite del MVP

Incluido:

- onboarding y perfil;
- cuentas;
- registro textual de gasto;
- transferencias necesarias para ahorro, efectivo y pago de TDC;
- importacion inicial por texto multilinea;
- categorizacion determinista y pendiente;
- consulta reciente y resumen;
- drafts y correcciones cuando la base de registro sea estable.

Excluido:

- imagenes y audio;
- asistente conversacional;
- memoria de preferencias;
- busqueda web;
- metas, deuda y analisis historico avanzado;
- CSV, archivos bancarios y sincronizacion automatica.

El MVP valida adopcion, baja friccion, retencion, costo y mantenibilidad antes de
habilitar funciones con mayor superficie de seguridad.

## 21. Criterios de aceptacion

Un flujo esta listo cuando:

- funciona de extremo a extremo sin integraciones reales en pruebas;
- no mezcla datos entre usuarios o perfiles;
- no confirma escrituras fallidas;
- ofrece una recuperacion accionable;
- mantiene disponible el registro textual basico;
- su costo, latencia y errores pueden medirse;
- tiene respuestas claras sobre que se guardo y que no;
- coincide con el modelo conceptual y el ER.
