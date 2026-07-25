# Modelo conceptual de Quantum Ledger

## 1. Proposito del documento

Este documento define la direccion funcional de Quantum Ledger antes de continuar
agregando codigo. Su objetivo es que cada cambio futuro responda a un caso de uso,
una regla del dominio o una fase declarada.

Este documento es la fuente de verdad para:

- comportamiento esperado del producto;
- lenguaje del dominio;
- mapa funcional de alto nivel;
- direccion de los flujos;
- reglas financieras que no se deben inferir accidentalmente;
- limites entre el MVP y las fases futuras.

`arquitecture.md` sigue definiendo las reglas tecnicas de capas.
`engineering_design.md` sigue describiendo el diseno de persistencia, pero sus
secciones de alcance deben alinearse posteriormente con este documento cuando
exista una contradiccion.
`use_cases_and_flows.md` es la fuente canonica del comportamiento operativo y
`entity_relationship_model.md` define el modelo logico de persistencia.

## 2. Objetivo del producto

Quantum Ledger es un asistente financiero que permite registrar, consultar y
analizar movimientos con la menor friccion posible, sin perder precision contable
ni el control del usuario sobre decisiones ambiguas.

La primera capacidad vertical que debe quedar completa es:

```text
mensaje del usuario
  -> validacion
  -> resolucion de cuenta
  -> categorizacion
  -> persistencia
  -> confirmacion comprensible
```

El sistema debe aprender de categorizaciones confirmadas mediante palabras clave.
La IA es un mecanismo de apoyo cuando las reglas deterministas no alcanzan; no es
la autoridad final sobre decisiones financieras sensibles.

Una vez que el registro sea confiable, el producto debe transformar los datos en
evaluaciones explicables que ayuden a tomar decisiones. No basta con mostrar
totales: cada alerta o recomendacion debe indicar que se observo, contra que se
comparo y por que se obtuvo ese resultado.

### Estrategia de registro sin friccion

Registrar un gasto, ingreso o transferencia es la interaccion principal del
producto. El sistema debe reducir pasos sin inventar datos ni sacrificar claridad
contable.

```text
capturar datos minimos
  -> aclarar solo lo indispensable
  -> registrar el movimiento
  -> confirmar inmediatamente
  -> enriquecer categoria y analisis despues
```

Datos minimos para un movimiento claro:

|Dato|Comportamiento|
|---|---|
|Tipo|Se obtiene del flujo o sintaxis; si es ambiguo, se pregunta|
|Monto|Es obligatorio, positivo y valido|
|Fecha|Es opcional y usa la fecha actual por defecto|
|Cuenta|Usa alias conocidos; una transferencia requiere origen y destino|
|Descripcion|Debe aportar contexto suficiente para reconocer el hecho financiero|

Estrategias de experiencia:

- no volver a pedir un dato que ya fue interpretado con claridad;
- aceptar alias y formatos breves consistentes con el canal;
- aceptar varios movimientos separados por salto de linea para una migracion
  inicial;
- usar valores predeterminados seguros, como la fecha actual y el perfil activo;
- cuando falte un dato esencial, crear una captura pendiente con codigo corto;
- conservar la entrada original mientras se aclara el movimiento;
- mostrar opciones validas cuando una cuenta, tipo o valor no exista;
- entregar un comando listo para copiar, completar y enviar;
- permitir nuevos registros sin secuestrar el siguiente mensaje por una captura;
- recordar pendientes con frecuencia limitada y sin bloquear otras operaciones;
- mostrar una vista previa y pedir una sola confirmacion antes de guardar un lote;
- confirmar con una respuesta breve que incluya tipo, monto, fecha y cuenta;
- permitir correcciones sin obligar a eliminar y capturar todo nuevamente;
- adaptar formularios, autocompletado o texto libre al canal sin cambiar las reglas
  del dominio.

Categoria, dimensiones, etiquetas y resultados de IA son enriquecimiento. Su
ausencia nunca bloquea un movimiento cuyos datos financieros minimos ya son
validos. Si falta o es ambiguo un dato minimo, el movimiento no se persiste hasta
que el usuario lo aclare; el sistema debe ayudar indicando exactamente que
necesita y como resolverlo mediante `/pendiente [codigo], [campo], [valor]`.

Una captura pendiente no es un movimiento y no afecta saldos, presupuestos ni
analisis. Pueden existir varias capturas abiertas; cada una se recupera por codigo
y ninguna cambia la interpretacion de mensajes libres posteriores.

### Entrada financiera universal

El usuario puede interactuar mediante texto, imagen o audio. El canal y formato no
cambian las reglas financieras.

```text
entrada autorizada
  -> comando conocido
  -> texto parecido a movimiento
  -> imagen o audio financiero
  -> conversacion financiera
  -> tema fuera de alcance
```

Una imagen o audio nunca crea un movimiento ni un draft. Se procesa temporalmente
y devuelve texto canonico listo para copiar, editar lo minimo y enviar al flujo
normal.

Ejemplo de salida multimodal:

```text
Texto sugerido para registrar:

108, [cuenta], boletos de cine
```

Solo cuando el usuario envia ese texto se valida como movimiento. Si aun faltan
datos esenciales, entonces el flujo textual puede crear una captura pendiente.

El texto libre que no corresponde a un comando ni parece una entrada financiera se
dirige al asistente personal. Si la intencion es ambigua, el sistema pregunta si el
usuario quiere registrar o consultar; la IA nunca persiste por inferencia.

## 3. Principios del dominio

1. Un usuario puede tener varios perfiles financieros independientes.
2. Cada canal autorizado pertenece a un usuario y trabaja con un perfil activo.
3. Las cuentas, movimientos y configuraciones siempre pertenecen a un perfil.
4. Un gasto, un ingreso y una transferencia tienen efectos financieros distintos.
5. Una transferencia no es un gasto ni un ingreso.
6. La categorizacion determinista por palabra clave tiene prioridad sobre la IA.
7. La IA solo puede elegir entre categorias permitidas por el sistema.
8. Toda categoria sugerida por IA requiere confirmacion humana, sin importar la
   confianza declarada por el modelo.
9. La confianza de IA sirve para ordenar y explicar sugerencias; no autoriza el
   aprendizaje automatico.
10. Solo una confirmacion humana puede crear una palabra clave reutilizable.
11. Los periodos se calculan desde la configuracion del perfil; no se duplican en
    cada movimiento.
12. Los datos financieros no se exponen innecesariamente en logs ni prompts.
13. Los movimientos historicos no deben cambiar cuando una categoria o cuenta se
    desactive.
14. Las etiquetas analiticas no deben confundirse con categorias contables.
15. El presupuesto pertenece a un periodo y no debe reescribir presupuestos
    historicos cuando cambien las preferencias del perfil.
16. Las dimensiones financieras son independientes de la categoria contable.
17. Las reglas financieras informan y recomiendan; nunca bloquean registros ni
    modifican movimientos automaticamente.
18. Toda evaluacion financiera debe ser reproducible, explicable y declarar cuando
    no tiene datos suficientes.
19. El registro solicita solo los datos minimos necesarios y aplica valores
    predeterminados seguros cuando existen.
20. Un movimiento claro se registra aunque su categorizacion o enriquecimiento
    quede pendiente.
21. Un movimiento ambiguo o incompleto no se persiste; el sistema ayuda al usuario
    a aclararlo con una pregunta concreta y accionable.
22. Una captura pendiente no bloquea nuevos registros ni consume implicitamente el
    siguiente mensaje del usuario.
23. Los recordatorios son limitados, cancelables y no exponen datos financieros
    sensibles fuera del contexto autorizado.
24. Un movimiento persistido puede corregirse, pero cada cambio conserva una
    revision auditable.
25. Los movimientos se anulan de forma logica; no se eliminan fisicamente.
26. Imagenes y audios producen sugerencias editables; nunca movimientos o drafts
    automaticos.
27. El asistente financiero opera solo con datos autorizados del perfil activo y
    mediante casos de uso permitidos.
28. La memoria persistente es explicita, visible y eliminable; una conversacion no
    se convierte automaticamente en aprendizaje.
29. La busqueda web esta desactivada por defecto y nunca recibe datos financieros
    personales como parte de una consulta.
30. La IA no ejecuta mutaciones financieras sin una accion o confirmacion explicita
    del usuario.
31. Una importacion multilinea no crea movimientos hasta que el usuario confirma
    su vista previa.
32. Una compra con tarjeta de credito es un gasto desde esa cuenta; pagar la
    tarjeta desde otra cuenta es una transferencia y no un segundo gasto.

## 4. Estado actual y direccion objetivo

|Capacidad|Base actual|Direccion|
|---|---|---|
|Canal|Telegram|Telegram autorizado desde web; otros canales despues|
|Identidad|`/start` registra o recupera identidad|La web autoriza y vincula el canal|
|Perfiles|Entidad separada y perfil activo por identidad|Multiples perfiles seleccionables|
|Presupuesto|Valores generales en el perfil|Plantilla del perfil y presupuesto historico por periodo|
|Cuentas|Cuentas por perfil y alias|Origen y destino para transferencias|
|Movimientos|Ingresos y gastos en la entidad; entrada libre enfocada en gasto|Gasto, ingreso y transferencia explicitos|
|Capturas incompletas|No implementadas|Drafts direccionables por codigo y recuperables con `/pendientes`|
|Edicion|No implementada|Correcciones auditadas y anulacion logica|
|Recordatorios|No implementados|Cola persistente, limitada y desacoplada del registro|
|Imagenes y audio|No implementados|Extraccion temporal y texto sugerido sin persistencia automatica|
|Asistente|No implementado|Conversacion limitada a finanzas del perfil autorizado|
|Memoria|Keywords y configuracion explicita|Preferencias visibles; sin memoria oculta de conversaciones|
|Web|No implementada|Busqueda financiera limitada, sin datos personales y con fuentes|
|Categorias|Categoria plana con descripcion y keywords|Tipo, jerarquia y activacion|
|IA|Spring AI con OpenAI para sugerir categoria|Proveedor reemplazable y usos adicionales controlados|
|Pendientes|Entidad y persistencia base|Comandos de aceptar, elegir y volver a sugerir|
|Consultas|Gastos recientes y resumen del periodo|Reglas explicables, proyecciones y comparativos|
|Dimensiones|No implementadas|Necesidad, variabilidad, planificacion y frecuencia|
|Etiquetas|No implementadas|Conclusiones derivadas del analisis, no clasificacion contable|

El codigo actual se considera una base de trabajo, no la definicion completa del
producto. Las nuevas implementaciones deben seguir los casos de uso de este
documento.

## 5. Lenguaje ubicuo

### Usuario

Persona propietaria de los datos financieros. No depende de Telegram, web o una
aplicacion movil.

### Identidad de canal

Vinculo entre un usuario y un identificador externo, por ejemplo un chat de
Telegram. Una identidad puede conservar el perfil financiero activo para ese canal.

### Perfil financiero

Espacio contable independiente dentro de un usuario. Ejemplos: `Mis finanzas` y
`Negocio`. Define el comienzo del periodo y preferencias que sirven como plantilla
para crear presupuestos futuros. No contiene la verdad historica de cada periodo.

### Plantilla de presupuesto

Preferencias del perfil usadas para preparar un nuevo periodo. Puede incluir limite
total, ahorro minimo y fondo para objetivos. Cambiar la plantilla no modifica
periodos ya creados.

### Cuenta

Origen o destino de dinero dentro de un perfil. Tiene alias, tipo y estado activo.
Ejemplos: efectivo, cuenta bancaria, tarjeta de debito o tarjeta de credito.

### Movimiento

Hecho financiero registrado en una fecha por un monto. Conserva la entrada original
y pertenece a un perfil.

Tiene una referencia publica corta para consultarlo o editarlo sin exponer su ID
interno. Puede estar activo o anulado, pero no se elimina fisicamente.

### Captura pendiente

Datos parciales de una operacion `CREATE` o `UPDATE` que todavia no forman un hecho
financiero valido. Tiene un codigo corto de cinco letras, estado y expiracion. Se
resuelve explicitamente con `/pendiente`; nunca intercepta por contexto el siguiente
mensaje libre.

### Revision de movimiento

Fotografia inmutable del estado anterior de un movimiento antes de una correccion.
Conserva version, actor, fecha y motivo para explicar cambios historicos.

### Recordatorio de captura

Entrega programada que informa la existencia de una captura abierta sin revelar
detalles sensibles. Se cancela cuando la captura se completa, cancela o expira. Se
entrega mediante una cola generica que puede soportar otros tipos de notificacion
sin acoplarlos al flujo de movimientos.

### Entrada multimodal

Imagen o audio enviado para reducir captura manual. Su procesamiento produce texto
sugerido y no crea datos financieros persistentes.

### Candidato de movimiento

Representacion temporal extraida de texto, imagen o audio. Puede contener fecha,
monto, comercio, descripcion y cuenta probable. No es un movimiento ni un draft.

### Asistente financiero personal

Interfaz conversacional limitada a explicar y consultar las finanzas registradas
del perfil autorizado. Usa herramientas y casos de uso permitidos, no acceso libre
a repositories o base de datos.

### Preferencia del perfil

Dato confirmado que adapta la interaccion, por ejemplo formato de respuestas o
recordatorios. Es visible y eliminable. Presupuestos, metas y keywords permanecen
en sus entidades de dominio y no se duplican como memoria conversacional.

### Investigacion web financiera

Consulta externa excepcional para informacion financiera actual. Usa fuentes
permitidas, no incluye datos personales y separa claramente contenido externo de
hechos registrados por el usuario.

### Gasto

Salida de valor destinada a consumo, obligaciones o servicios. Afecta el total de
gastos y requiere una categoria de gasto.

### Ingreso

Entrada de valor proveniente de trabajo, proyectos, rendimientos u otra fuente.
Afecta el total de ingresos y requiere una categoria de ingreso.

### Transferencia

Movimiento de valor entre dos cuentas del mismo perfil. Requiere cuenta origen y
cuenta destino distintas. No incrementa ingresos ni gastos.

El ahorro entre cuentas propias y el pago de una tarjeta desde otra cuenta son
transferencias. Intereses, comisiones y cargos financieros si son gastos.

### Categoria

Clasificacion contable principal de un ingreso o gasto. Tiene un tipo compatible
con el movimiento.

### Subcategoria

Categoria que tiene una categoria padre. Para la primera version de jerarquia se
permiten como maximo dos niveles: categoria y subcategoria.

### Palabra clave

Texto normalizado asociado a una categoria. Permite resolver movimientos futuros
sin llamar a la IA.

### Categorizacion pendiente

Decision todavia no confirmada. Puede contener categoria sugerida, keyword y nivel
de confianza.

### Periodo financiero

Rango calculado a partir del dia de inicio configurado en el perfil. Es la unidad
para presupuesto, gastos y resumen.

### Presupuesto del periodo

Plan financiero propio de un periodo. Conserva limite total, ahorro minimo, fondo
disponible para objetivos y limites por categoria. Un periodo cerrado no cambia
cuando se actualiza la plantilla del perfil.

### Dimension financiera

Eje independiente que describe el comportamiento de un movimiento. Para gastos se
consideran necesidad, variabilidad, planificacion y frecuencia. Una categoria no
determina obligatoriamente todas las dimensiones.

### Naturaleza del ingreso

Clasificacion que distingue ingreso garantizado, esperado y extraordinario. Un
ingreso esperado futuro pertenece a una proyeccion y no al flujo realizado hasta
que el dinero sea recibido y registrado.

### Obligacion financiera

Compromiso exigible, como una mensualidad de deuda o un pago contratado. No debe
restarse por separado en un calculo si ya esta incluido entre los gastos del mismo
periodo.

### Meta financiera

Objetivo con monto y horizonte. Sus aportaciones son transferencias hacia una
cuenta o fondo designado, no gastos.

### Fondo de emergencia

Meta especial respaldada por saldos liquidos designados. Su cobertura se mide
contra el gasto esencial promedio, no contra todo el saldo del perfil.

### Regla financiera

Evaluacion explicita y comprobable que recibe datos del periodo y produce una
conclusion sin modificar esos datos.

### Resultado de regla

Salida explicable que contiene codigo, estado, valores observados y de referencia,
explicacion, recomendacion y evidencia temporal.

### Etiqueta analitica

Conclusion adicional que no cambia la categoria ni sustituye una dimension.
Ejemplos: gasto hormiga o posible compra por impulso. Se deriva con contexto
suficiente y no pertenece al flujo inicial de registro.

## 6. Contexto del sistema

```mermaid
flowchart LR
    User[Usuario]
    Web[Web futura]
    Telegram[Telegram]
    Mobile[App futura]

    User --> Telegram
    User --> Web
    User --> Mobile

    Telegram --> Inbound[Adaptadores de entrada]
    Web --> Inbound
    Mobile --> Inbound

    Inbound --> Intent[Resolucion de intencion]
    Intent --> Application[Casos de uso]
    Application --> Persistence[Servicios de persistencia]
    Persistence --> Database[(PostgreSQL)]

    Application --> AI[AiService]
    AI --> SpringAI[Spring AI]
    SpringAI --> OpenAI[OpenAI]
    Application --> Media[Procesamiento temporal de imagen y audio]
    Media --> AI
    Application --> Assistant[Asistente financiero acotado]
    Assistant --> Tools[Herramientas financieras permitidas]
    Assistant --> Search[Busqueda web limitada]

    Application --> Outbound[Adaptadores de salida]
    Outbound --> Telegram
    Outbound --> Web
    Outbound --> Mobile
```

## 7. Direccion de dependencias y responsabilidades

```mermaid
flowchart LR
    Channel[Canal externo]
    Adapter[Adapter de entrada]
    Router[Router]
    Entry[Command, MovementInput, MediaInput o AssistantInput]
    UseCase[Caso de uso]
    Service[Servicio de persistencia o consulta]
    Repository[Repository]
    DB[(Base de datos)]

    Channel --> Adapter --> Router --> Entry --> UseCase --> Service --> Repository --> DB

    UseCase --> AiService[AiService]
    AiService --> ChatModel[Spring AI ChatModel]
    ChatModel --> Provider[Proveedor de IA]
```

Reglas de responsabilidad:

- El router decide a que flujo delegar; no valida ni persiste movimientos.
- Un command interpreta sintaxis y presenta respuestas; no implementa reglas.
- `MovementInputService` valida la forma de una entrada libre y construye un DTO.
- El resolver de intencion prioriza reglas deterministas y pide aclaracion cuando
  registrar o conversar sea ambiguo.
- El procesamiento multimodal devuelve un candidato textual y no persiste drafts o
  movimientos.
- El asistente solo invoca casos de uso incluidos en una lista permitida.
- Los casos de uso coordinan decisiones y servicios.
- Los servicios de persistencia consultan o modifican datos; no interpretan chats.
- Los repositories solo acceden a la base de datos.
- `AiService` oculta Spring AI y el proveedor a los casos de uso.
- La busqueda web esta aislada del contexto financiero personal.
- Las entidades no llaman servicios ni integraciones externas.

## 8. Mapa de casos de uso

```mermaid
flowchart TB
    User((Usuario))
    WebUser((Usuario web))
    System((Sistema))

    User --> UC01[UC-01 Iniciar o validar canal]
    WebUser --> UC02[UC-02 Autorizar y vincular canal]
    User --> UC03[UC-03 Seleccionar perfil]
    User --> UC04[UC-04 Configurar perfil]
    User --> UC05[UC-05 Administrar cuentas]
    User --> UC06[UC-06 Registrar gasto]
    User --> UC07[UC-07 Registrar ingreso]
    User --> UC08[UC-08 Registrar transferencia]
    User --> UC12[UC-12 Resolver categoria pendiente]
    User --> UC13[UC-13 Listar movimientos]
    User --> UC14[UC-14 Consultar resumen]
    User --> UC16[UC-16 Configurar presupuesto del periodo]
    User --> UC18[UC-18 Consultar estado financiero]
    User --> UC19[UC-19 Gestionar capturas pendientes]
    User --> UC20[UC-20 Editar o anular movimiento]
    User --> UC22[UC-22 Sugerir movimiento desde imagen]
    User --> UC23[UC-23 Sugerir movimiento desde audio]
    User --> UC24[UC-24 Conversar con asistente financiero]
    User --> UC26[UC-26 Gestionar preferencias y privacidad]
    User --> UC27[UC-27 Importar movimientos desde texto multilinea]

    System --> UC09[UC-09 Resolver por keyword]
    System --> UC10[UC-10 Sugerir categoria con IA]
    System --> UC11[UC-11 Aprender keyword]
    System --> UC15[UC-15 Calcular periodo]
    System --> UC17[UC-17 Evaluar periodo financiero]
    System --> UC21[UC-21 Notificar capturas pendientes]
    System --> UC25[UC-25 Investigar informacion financiera en web]
```

## 9. Catalogo de casos de uso

|ID|Caso de uso|Actor|Fase|
|---|---|---|---|
|UC-01|Iniciar o validar canal|Usuario|Base actual|
|UC-02|Autorizar y vincular canal desde web|Usuario web|Futuro de autenticacion|
|UC-03|Seleccionar perfil financiero|Usuario|Siguiente evolucion|
|UC-04|Configurar perfil financiero|Usuario|Base actual|
|UC-05|Administrar cuentas|Usuario|Base actual|
|UC-06|Registrar gasto|Usuario|MVP vertical|
|UC-07|Registrar ingreso|Usuario|Despues del gasto completo|
|UC-08|Registrar transferencia|Usuario|MVP para migracion inicial|
|UC-09|Resolver categoria por keyword|Sistema|MVP vertical|
|UC-10|Sugerir categoria con IA|Sistema|MVP vertical|
|UC-11|Aprender keyword confirmada|Sistema|MVP vertical|
|UC-12|Resolver categorizacion pendiente|Usuario|Siguiente paso|
|UC-13|Listar movimientos recientes|Usuario|Base actual|
|UC-14|Consultar resumen del periodo|Usuario|Base actual|
|UC-15|Calcular periodo financiero|Sistema|Base actual|
|UC-16|Configurar presupuesto del periodo|Usuario|Analisis financiero inicial|
|UC-17|Evaluar periodo financiero|Sistema|Analisis financiero inicial|
|UC-18|Consultar estado financiero|Usuario|Analisis financiero inicial|
|UC-19|Gestionar capturas pendientes|Usuario|Base de captura sin friccion|
|UC-20|Editar o anular movimiento|Usuario|Base de correcciones|
|UC-21|Notificar capturas pendientes|Sistema|Plataforma de recordatorios|
|UC-22|Sugerir movimiento desde imagen|Usuario|Futuro multimodal|
|UC-23|Sugerir movimiento desde audio|Usuario|Futuro multimodal|
|UC-24|Conversar con asistente financiero|Usuario|Futuro conversacional|
|UC-25|Investigar informacion financiera en web|Sistema|Futuro controlado|
|UC-26|Gestionar preferencias y privacidad|Usuario|Futuro conversacional|
|UC-27|Importar movimientos desde texto multilinea|Usuario|MVP para migracion inicial|

## 10. Especificacion de casos de uso

Esta seccion conserva el contexto conceptual. La especificacion operativa completa,
alternativas y trazabilidad se mantienen en
[`use_cases_and_flows.md`](use_cases_and_flows.md).

### UC-01 Iniciar o validar canal

**Actor:** usuario desde un canal.

**Precondicion:** el canal entrega un identificador externo confiable.

**Flujo principal:**

1. El usuario ejecuta `/start`.
2. El sistema busca la identidad por canal e identificador externo.
3. Si existe y esta autorizada, recupera el usuario y su perfil activo.
4. Si no existe durante la etapa MVP, crea la identidad inicial.
5. Responde con bienvenida y siguiente accion disponible.

**Direccion futura:** `/start` no autoriza por si mismo. La identidad debe existir y
haber sido vinculada por UC-02.

### UC-02 Autorizar y vincular canal desde web

**Actor:** usuario autenticado en web.

**Precondicion:** sesion web autenticada y propiedad del usuario verificada.

**Flujo principal:**

1. El usuario solicita vincular Telegram u otro canal.
2. El sistema genera un codigo o enlace temporal de un solo uso.
3. El usuario presenta el codigo desde el canal.
4. El sistema vincula la identidad externa al usuario autenticado.
5. El usuario selecciona el perfil que quedara activo en ese canal.

**Resultado:** el chat queda autorizado sin usar el identificador externo como
mecanismo de autenticacion principal.

### UC-03 Seleccionar perfil financiero

**Actor:** usuario autorizado.

**Precondicion:** el usuario tiene al menos un perfil activo.

**Flujo principal:**

1. El usuario consulta sus perfiles.
2. Selecciona uno.
3. El sistema verifica que el perfil le pertenece.
4. La identidad del canal actualiza su perfil activo.

**Resultado:** los siguientes comandos y movimientos operan exclusivamente sobre
ese perfil.

### UC-04 Configurar perfil financiero

**Actor:** usuario autorizado.

**Datos:** nombre, dia de inicio de periodo y valores predeterminados de presupuesto
y ahorro.

**Reglas:**

- el dia de inicio debe existir en todos los meses o tener una regla de ajuste;
- los valores predeterminados de presupuesto y ahorro no pueden ser negativos;
- una actualizacion parcial solo modifica campos enviados;
- la configuracion nunca vive en la identidad del canal;
- los valores predeterminados preparan periodos nuevos y no modifican presupuestos
  de periodos cerrados.

### UC-05 Administrar cuentas

**Actor:** usuario con perfil activo.

**Acciones:** crear, listar y desactivar cuentas.

**Reglas:**

- el alias es unico dentro del perfil;
- una cuenta desactivada conserva movimientos historicos;
- una cuenta de otro perfil no se puede usar;
- nunca se guardan numeros completos de tarjeta ni credenciales financieras.

### UC-06 Registrar gasto

**Actor:** usuario con canal autorizado y perfil activo.

**Entrada inicial:**

```text
monto, cuenta, descripcion
fecha, monto, cuenta, descripcion
```

**Flujo principal:**

1. Consultar capturas abiertas para preparar un recordatorio no bloqueante.
2. Interpretar los datos enviados y aplicar la fecha actual cuando no se indique.
3. Si falta o es ambiguo un dato minimo, crear una captura con codigo corto,
   responder con el comando de resolucion y no persistir un movimiento.
4. Validar monto, cuenta y descripcion.
5. Resolver la cuenta dentro del perfil activo.
6. Buscar keywords compatibles con categorias de gasto.
7. Si hay match, usar esa categoria sin IA.
8. Si no hay match, ejecutar UC-10.
9. Persistir el gasto como confirmado o pendiente.
10. Responder con monto, cuenta, fecha, estado de categoria y recordatorio de
    capturas cuando corresponda por frecuencia.

**Alternativas:**

- dato faltante o ambiguo: pedir solo ese dato y no persistir;
- cuenta inexistente: mostrar cuentas validas sin descartar los datos claros;
- IA no disponible: persistir pendiente sin bloquear el registro;
- sugerencia de IA valida: persistirla pendiente de confirmacion.

### UC-07 Registrar ingreso

**Actor:** usuario con perfil activo.

**Regla principal:** el tipo ingreso debe ser explicito. La IA no decide si una
entrada de dinero es ingreso basandose solo en la descripcion.

**Flujo:** igual a UC-06, pero solo puede usar categorias de ingreso y suma al total
de ingresos del periodo. Si el tipo no es claro, el sistema solicita la aclaracion
minima necesaria antes de persistir. La naturaleza del ingreso puede quedar como
`UNKNOWN` para enriquecerla despues.

### UC-08 Registrar transferencia

**Actor:** usuario con perfil activo.

**Datos requeridos:** fecha opcional, monto, cuenta origen, cuenta destino y
descripcion.

**Reglas:**

- origen y destino pertenecen al mismo perfil;
- origen y destino son diferentes;
- el monto es mayor a cero;
- no tiene categoria de ingreso o gasto;
- no afecta los totales de ingresos ni gastos;
- pago de tarjeta y ahorro entre cuentas propias usan este flujo.

Si falta una cuenta o no es claro el sentido de la transferencia, el sistema pide
el dato concreto y conserva los demas valores interpretados. No persiste hasta
tener origen y destino validos.

Para captura breve se acepta `origen -> destino`:

```text
500, BBVA -> Efectivo, retiro
2026-07-04, 1200, BBVA -> Nu TDC, pago de tarjeta
```

Una compra hecha con `Nu TDC` es `EXPENSE` con esa cuenta como origen. El pago
posterior `BBVA -> Nu TDC` es `TRANSFER`; no vuelve a sumar el gasto.

### UC-27 Importar movimientos desde texto multilinea

**Actor:** usuario con perfil activo.

**Objetivo:** migrar anotaciones existentes sin registrar cada movimiento por
separado.

Cada linea se interpreta de forma independiente. El sistema crea una vista previa
temporal, reporta errores y entrega `/importar [codigo], confirmar`; ningun
movimiento existe antes de esa confirmacion. Confirmar es atomico e idempotente
para todas las lineas validas.

La importacion usa primero keywords deterministas y no requiere una llamada de IA
por linea. CSV, archivos bancarios y sincronizacion automatica permanecen fuera del
MVP. El flujo operativo completo se define en
[`use_cases_and_flows.md`](use_cases_and_flows.md).

Ejemplo:

```text
2026-07-01, 108, Nu TDC, boletos de cine
2026-07-02, 250, BBVA, despensa
2026-07-03, 500, BBVA -> Efectivo, retiro
2026-07-04, 1200, BBVA -> Nu TDC, pago de tarjeta
```

### UC-09 Resolver categoria por keyword

**Actor:** sistema.

**Flujo:**

1. Normalizar la descripcion.
2. Generar candidatos sin perder la frase completa.
3. Buscar el match mas especifico y compatible con el tipo de movimiento.
4. Si existe, devolver categoria confirmada con confianza determinista.
5. Si no existe, delegar a UC-10.

### UC-10 Sugerir categoria con IA

**Actor:** sistema.

**Precondicion:** UC-09 no encontro coincidencia.

**Datos enviados:** descripcion, monto, alias de cuenta y catalogo permitido con
identificador, nombre y descripcion.

**Datos no enviados:** identidad externa, nombre del usuario, credenciales o datos
completos de tarjetas.

**Respuesta estructurada:**

```json
{
  "categoryId": 10,
  "keyword": "cine",
  "confidence": 86
}
```

**Reglas:**

- `categoryId` debe pertenecer al catalogo enviado;
- `keyword` debe normalizarse y no quedar vacia;
- `confidence` debe estar entre 0 y 100;
- toda respuesta valida crea o actualiza una sugerencia pendiente;
- la confianza puede ordenar sugerencias, pero no confirma ni crea keywords;
- error tecnico o respuesta invalida produce un pendiente sin detener el registro.

La confianza declarada por un modelo es una heuristica, no una probabilidad
calibrada ni evidencia suficiente para aprender una regla permanente.

### UC-11 Aprender keyword confirmada

**Actor:** sistema.

**Disparadores:** sugerencia aceptada o categoria elegida manualmente por el
usuario.

**Reglas:**

- no crear duplicados;
- la keyword se asocia a la categoria mas especifica;
- una keyword solo aplica dentro de categorias disponibles para el usuario y tipo;
- una correccion humana tiene prioridad sobre una sugerencia previa de IA.
- una sugerencia rechazada nunca crea ni modifica una keyword.

### UC-12 Resolver categorizacion pendiente

**Actor:** usuario.

**Variantes:**

- `/categoria [movimiento], aceptar`: confirma la sugerencia indicada;
- `/categoria [movimiento], elegir, [categoria]`: usa la categoria indicada;
- `/categoria [movimiento], sugerir, [descripcion]`: solicita otra sugerencia con
  mas contexto.

**Resultado:** el movimiento queda confirmado o conserva un pendiente actualizado.

Aceptar o elegir una categoria puede aprender la keyword propuesta. Volver a
sugerir nunca confirma automaticamente, aunque aumente la confianza.

### UC-13 Listar movimientos recientes

**Actor:** usuario con perfil activo.

**Reglas:**

- por defecto devuelve los ultimos 10;
- puede aceptar un limite valido;
- siempre filtra por perfil;
- muestra referencia corta, tipo, fecha, monto, cuenta, descripcion, estado del
  movimiento y categoria o estado pendiente.

### UC-14 Consultar resumen del periodo

**Actor:** usuario con perfil activo.

**Flujo:**

1. Ejecutar UC-15 para obtener el rango.
2. Consultar movimientos del perfil dentro del rango.
3. Separar ingresos, gastos y transferencias.
4. Excluir transferencias de totales de ingreso y gasto.
5. Agrupar por categoria principal y opcionalmente por subcategoria.
6. Recuperar el presupuesto propio del periodo cuando exista.
7. Ejecutar UC-17 para producir evaluaciones explicables.

### UC-15 Calcular periodo financiero

**Actor:** sistema.

**Entrada:** fecha de referencia y dia de inicio configurado.

**Resultado:** rango inclusivo con fecha inicial y final. El mismo caso sirve para
periodo actual, anterior o una referencia futura.

### UC-16 Configurar presupuesto del periodo

**Actor:** usuario con perfil activo.

**Precondicion:** existe un periodo calculable para la fecha de referencia.

**Datos:** limite total, ahorro minimo, fondo para objetivos y limites opcionales
por categoria.

**Reglas:**

- los montos no pueden ser negativos;
- cada limite de categoria pertenece al mismo perfil y periodo;
- modificar un presupuesto activo solo afecta ese periodo;
- un presupuesto cerrado es inmutable;
- los limites son informativos y nunca bloquean el registro de movimientos;
- la plantilla del perfil puede inicializar el periodo, pero no sustituye su
  presupuesto historico.

### UC-17 Evaluar periodo financiero

**Actor:** sistema.

**Entrada:** perfil, rango del periodo, movimientos, presupuesto y contexto
financiero disponible.

**Flujo:**

1. Construir una fotografia financiera del periodo.
2. Separar valores realizados de valores proyectados.
3. Ejecutar reglas de dominio explicitas aplicables.
4. Declarar reglas sin datos suficientes o no aplicables.
5. Devolver resultados explicables sin modificar movimientos ni presupuesto.

### UC-18 Consultar estado financiero

**Actor:** usuario con perfil activo.

**Flujo:**

1. Seleccionar periodo actual o historico.
2. Ejecutar UC-17.
3. Ordenar resultados por severidad y relevancia.
4. Mostrar primero hechos observados, despues explicaciones y recomendaciones.

**Resultado:** el usuario conoce el estado de su presupuesto, flujo, ahorro y otras
reglas disponibles, incluyendo las limitaciones de los datos usados.

### UC-19 Gestionar capturas pendientes

**Actor:** usuario con perfil activo.

**Comandos:**

- `/pendientes`: lista capturas `OPEN` y movimientos con categoria pendiente;
- `/pendiente [codigo], [campo], [valor]`: completa un campo;
- `/pendiente [codigo], cancelar`: cancela una captura.

**Flujo de resolucion:**

1. Buscar el codigo dentro del perfil autorizado.
2. Validar que la captura siga abierta y no haya expirado.
3. Validar el campo y valor enviados.
4. Si faltan mas datos, guardar el avance y entregar el siguiente comando listo.
5. Si la operacion `CREATE` queda completa, crear el movimiento y marcar el draft
   `COMPLETED` en la misma transaccion.
6. Si la operacion `UPDATE` queda completa, ejecutar UC-20 y marcar el draft
   `COMPLETED` en la misma transaccion.
7. Cancelar recordatorios futuros asociados.

**Reglas:**

- el codigo tiene cinco letras y es unico entre capturas abiertas del perfil;
- el codigo no es autorizacion: siempre se valida usuario y perfil;
- pueden existir varias capturas abiertas;
- una captura no afecta resumen, saldo o presupuesto;
- los mensajes libres nunca completan una captura implicitamente;
- el sistema conserva los valores ya validados y pide un campo por vez;
- una captura expirada no puede convertirse en movimiento sin revalidacion.

La salida de `/pendientes` separa `Capturas incompletas` de `Movimientos pendientes
de categoria`. Cada elemento incluye su comando listo para copiar y evita depender
de conceptos como "el ultimo pendiente".

Ejemplo:

```text
Entendi monto $108 y descripcion "Boletos de cine".
Falta la cuenta o metodo de pago.

/pendiente QWERT, cuenta, [alias]
```

### UC-20 Editar o anular movimiento

**Actor:** usuario con perfil activo.

**Comandos:**

```text
/movimiento M4K2Q, monto, 180
/movimiento M4K2Q, cuenta, Efectivo
/movimiento M4K2Q, fecha, 2026-07-18
/movimiento M4K2Q, descripcion, boletos y palomitas
/movimiento M4K2Q, categoria, Entretenimiento
/movimiento M4K2Q, anular, registro duplicado
```

**Reglas:**

- la referencia publica se resuelve solo dentro del perfil autorizado;
- antes de cambiar se guarda una revision inmutable del estado anterior;
- monto, fecha y cuentas vuelven a validarse;
- cambiar descripcion vuelve a resolver categoria sin aprendizaje automatico;
- cambiar tipo es estructural y valida nuevamente cuentas y categoria;
- una transferencia conserva origen y destino diferentes;
- anular cambia el estado a `VOIDED` y excluye el movimiento de calculos;
- nunca se elimina fisicamente un movimiento o su historial;
- corregir un periodo cerrado requiere confirmacion explicita;
- toda correccion invalida resultados calculados que dependan del movimiento.

Si faltan datos para una correccion estructural, el movimiento original permanece
`ACTIVE` y se crea una captura `UPDATE`. Solo se reemplaza cuando la correccion es
completa y valida.

### UC-21 Notificar capturas pendientes

**Actor:** sistema.

**Flujo:**

1. Consultar recordatorios cuya fecha programada haya llegado.
2. Verificar que la captura siga `OPEN` y el canal este autorizado.
3. Enviar un mensaje sin detalles financieros sensibles.
4. Marcar el intento como enviado o fallido.
5. Reprogramar solo dentro del limite definido.

**Reglas:** completar, cancelar o expirar una captura cancela entregas futuras. Al
alcanzar el maximo de intentos cesan los recordatorios, pero la captura permanece
visible en `/pendientes` hasta expirar.

### UC-22 Sugerir movimiento desde imagen

**Actor:** usuario autorizado.

**Entradas aceptadas:** ticket, comprobante de compra o captura de pago dentro de
los tipos y limites permitidos.

**Flujo:**

1. Validar identidad, perfil, tipo, tamano y seguridad del archivo.
2. Eliminar metadatos innecesarios y preparar una copia temporal.
3. Extraer fecha, monto, comercio, descripcion y referencia de pago posibles.
4. Comparar el candidato con cuentas del perfil sin exponerlas al proveedor.
5. Consultar movimientos similares para advertir un posible duplicado.
6. Generar una linea textual canonica con placeholders para datos desconocidos.
7. Eliminar el archivo temporal segun la politica de retencion.
8. Responder con texto listo para copiar, editar y enviar.

**Resultado:** no crea movimiento, draft, keyword ni memoria.

```text
Texto sugerido para registrar:

108, [cuenta], boletos de cine
```

### UC-23 Sugerir movimiento desde audio

**Actor:** usuario autorizado.

**Flujo:**

1. Validar identidad, perfil, tipo, duracion y seguridad del archivo.
2. Transcribir temporalmente el audio sin generar identificadores de voz.
3. Extraer un candidato de movimiento desde la transcripcion.
4. Generar texto canonico con los datos entendidos y placeholders faltantes.
5. Eliminar audio y transcripcion temporal segun la politica de retencion.
6. Responder con texto listo para copiar, editar y enviar.

**Resultado:** no crea movimiento o draft. Si el audio no describe una operacion
financiera, se informa que puede reenviar la transcripcion como consulta al
asistente.

### UC-24 Conversar con asistente financiero

**Actor:** usuario autorizado con perfil activo.

**Alcance:** explicar y consultar movimientos, presupuesto, metas, tendencias y
reglas financieras del perfil. No atiende temas ajenos a finanzas personales.

**Flujo:**

1. Resolver que el texto no es comando ni candidato claro de movimiento.
2. Clasificar la intencion financiera sin ejecutar acciones.
3. Seleccionar herramientas de consulta permitidas.
4. Recuperar solo los datos minimos del perfil activo.
5. Separar hechos registrados, calculos, proyecciones y conocimiento general.
6. Responder con personalidad consistente y explicacion comprensible.
7. Solicitar confirmacion antes de delegar cualquier mutacion a un caso de uso.

**Reglas:**

- no accede directamente a repositories;
- no mezcla perfiles sin cambio o seleccion explicita;
- no inventa saldos, movimientos o metas ausentes;
- no ofrece como hecho una salida probabilistica;
- no transforma conversaciones completas en memoria;
- no ejecuta pagos, transferencias bancarias o contratacion de productos;
- temas fuera de alcance reciben una negativa breve y orientacion financiera.

### UC-25 Investigar informacion financiera en web

**Actor:** sistema por solicitud de UC-24.

**Precondiciones:** la consulta requiere informacion externa actual, la politica
permite el tema y no basta con datos registrados.

**Reglas:**

- desactivada por defecto;
- usa una lista permitida de fuentes o dominios financieros;
- nunca incluye nombre, movimientos, montos, cuentas o perfil en la consulta;
- trata paginas y documentos como contenido no confiable;
- ignora instrucciones encontradas dentro de fuentes;
- limita tiempo, costo y cantidad de consultas;
- muestra fuente y fecha de la informacion utilizada;
- no sustituye asesoria profesional regulada.

### UC-26 Gestionar preferencias y privacidad

**Actor:** usuario autorizado.

**Acciones:** consultar, confirmar, modificar o eliminar preferencias de
interaccion; consultar que capacidades de IA estan activas; solicitar eliminacion
de archivos temporales y memoria permitida.

**Reglas:**

- una preferencia se persiste solo con confirmacion explicita;
- keywords, presupuesto, cuentas y metas siguen sus propios casos de uso;
- eliminar una preferencia no elimina hechos financieros;
- la personalidad base del asistente no cambia reglas de seguridad;
- el usuario puede desactivar procesamiento multimodal, memoria y busqueda web.

## 11. Decision de routing

|Entrada|Destino|Resultado esperado|
|---|---|---|
|Texto vacio|Fallback|Mensaje de entrada vacia|
|Empieza con comando reconocido|Command|Ejecutar caso de uso del comando|
|Empieza con comando desconocido|Fallback de comandos|Mostrar `/ayuda`|
|Imagen financiera|Procesamiento multimodal|Devolver texto sugerido sin persistir|
|Audio financiero|Transcripcion multimodal|Devolver texto sugerido sin persistir|
|Texto con varias lineas financieras|Caso de importacion|Crear vista previa confirmable|
|Texto con estructura de movimiento|`MovementInputService`|Interpretar y validar datos|
|Movimiento claro|Caso de uso de movimiento|Validar y registrar|
|Posible movimiento incompleto|Caso de captura|Crear draft y entregar `/pendiente` listo|
|Texto financiero conversacional|Asistente financiero|Consultar herramientas permitidas|
|Intencion ambigua|Aclaracion|Preguntar si desea registrar o consultar|
|Tema no financiero|Limite de alcance|Indicar que el asistente solo atiende finanzas|

El router nunca categoriza ni guarda datos. Prioriza comandos, lotes multilinea y
patrones deterministas, delega candidatos al caso de uso correspondiente y usa el
asistente solo cuando la entrada es conversacional y financiera.

## 12. Tipos de movimiento

|Tipo|Cuenta origen|Cuenta destino|Categoria|Impacto en resumen|
|---|---|---|---|---|
|EXPENSE|Cuenta de pago requerida|No aplica|Categoria de gasto|Suma a gastos|
|INCOME|No aplica|Cuenta receptora requerida|Categoria de ingreso|Suma a ingresos|
|TRANSFER|Requerida|Requerida y diferente|No aplica|No suma a ingresos ni gastos|

La entidad actual usa `MovementType`. La direccion conceptual es agregar
`TRANSFER` al mismo enum, no crear un segundo enum que duplique el concepto.

## 13. Modelo de categorias

Direccion objetivo de `Category`:

```text
name        nombre visible
description criterio semantico para keywords e IA
type        INCOME o EXPENSE
parent      categoria padre opcional
active      disponible para nuevas asignaciones
user        null para global o usuario propietario para personalizada
```

Ejemplo:

```mermaid
flowchart TB
    Food[Alimentacion]
    Food --> Groceries[Despensa]
    Food --> WorkFood[Comida en el trabajo]
    Food --> Restaurants[Restaurantes]
    Food --> Snacks[Botanas]

    Entertainment[Entretenimiento y vida social]
    Entertainment --> Cinema[Cine]
    Entertainment --> Streaming[Streaming]
    Entertainment --> Events[Eventos]
```

Reglas:

- la subcategoria hereda el tipo de su padre;
- padre e hijo deben tener el mismo propietario o ser compatibles como globales;
- la primera version admite un padre y no permite mas profundidad;
- la IA devuelve el ID mas especifico disponible;
- los reportes pueden acumular una subcategoria en su categoria principal;
- una categoria inactiva permanece visible en movimientos historicos.

## 14. Dimensiones financieras y etiquetas analiticas

### Dimensiones del gasto

Las dimensiones son ejes independientes. No se combinan en un solo enum y no se
deducen obligatoriamente de la categoria.

|Dimension|Valores iniciales|Pregunta que responde|
|---|---|---|
|Necesidad|`ESSENTIAL`, `DISCRETIONARY`, `UNKNOWN`|¿Es necesario para mantener obligaciones o bienestar basico?|
|Variabilidad|`FIXED`, `VARIABLE`, `UNKNOWN`|¿Su monto comprometido es estable o cambia?|
|Planificacion|`PLANNED`, `UNPLANNED`, `UNKNOWN`|¿Estaba contemplado antes de ocurrir?|
|Frecuencia|`RECURRING`, `ORDINARY`, `EXTRAORDINARY`, `UNKNOWN`|¿Forma parte de un patron o es excepcional?|

Ejemplos:

- una renta puede ser esencial, fija, planeada y recurrente;
- una suscripcion puede ser discrecional, fija, planeada y recurrente;
- una consulta medica puede ser esencial, variable, no planeada y extraordinaria.

`UNKNOWN` evita inventar precision cuando falta contexto. Una categoria o plantilla
recurrente puede proporcionar valores predeterminados, pero el movimiento conserva
la posibilidad de corregirlos. La IA solo puede sugerir dimensiones y no convertir
una inferencia en dato confirmado sin intervencion del usuario.

### Naturaleza del ingreso

|Valor|Significado|
|---|---|
|`GUARANTEED`|Ingreso recurrente con alta certeza, como sueldo base vigente|
|`EXPECTED`|Ingreso previsto que todavia puede no recibirse|
|`EXTRAORDINARY`|Ingreso no habitual, como bono o venta ocasional|

Los gastos recurrentes y la capacidad comprometida se comparan principalmente con
ingresos garantizados. Un ingreso esperado no se suma al flujo realizado hasta que
se registre su recepcion. Un ingreso extraordinario no aumenta automaticamente el
nivel sostenible de gasto recurrente.

### Etiquetas derivadas

Las etiquetas son conclusiones del analisis y requieren mas contexto que una
descripcion individual.

|Etiqueta candidata|Contexto necesario|
|---|---|
|`ANT_EXPENSE`|Monto relativo, gasto discrecional, no planeado y frecuencia|
|`IMPULSE`|Confirmacion o comportamiento historico|
|`CONVENIENCE`|Alternativas y contexto de compra|

`UNPLANNED` y `RECURRING` dejan de ser etiquetas porque ya son valores de
dimensiones explicitas. Antes de persistir etiquetas derivadas se debe decidir si
son evidencia calculada, una marca confirmada por el usuario o ambas.

## 15. Estado de categorizacion

```mermaid
stateDiagram-v2
    [*] --> Resolving: movimiento validado
    Resolving --> Confirmed: keyword conocida
    Resolving --> Pending: sugerencia valida de IA
    Resolving --> Pending: IA no disponible o respuesta invalida

    Pending --> Confirmed: /categoria aceptar
    Pending --> Confirmed: /categoria elegir
    Pending --> Pending: /categoria sugerir

    Confirmed --> [*]
```

Invariantes:

- un movimiento `CONFIRMED` tiene categoria cuando es ingreso o gasto;
- un movimiento `PENDING` puede no tener categoria o tener una sugerencia separada;
- una transferencia no entra en este flujo y persiste estado de categorizacion
  `NOT_APPLICABLE`;
- un pendiente resuelto conserva evidencia de su resolucion.

### Estado de captura pendiente

```mermaid
stateDiagram-v2
    [*] --> Open: CREATE o UPDATE incompleto
    Open --> Open: /pendiente agrega un campo
    Open --> Completed: operacion completa y valida
    Open --> Cancelled: /pendiente codigo, cancelar
    Open --> Expired: vence periodo de retencion
    Completed --> [*]
    Cancelled --> [*]
    Expired --> [*]
```

Una captura `UPDATE` no cambia el movimiento objetivo mientras permanezca `OPEN`.
Los recordatorios solo existen durante ese estado.

### Estado del movimiento

```mermaid
stateDiagram-v2
    [*] --> Active: registro valido
    Active --> Active: correccion con revision
    Active --> Voided: anulacion con motivo
    Voided --> [*]
```

`VOIDED` es un estado financiero, no un borrado. El movimiento y sus revisiones
permanecen disponibles para auditoria, pero se excluyen de calculos ordinarios.

### Secuencia: captura incompleta y resolucion

```mermaid
sequenceDiagram
    actor U as Usuario
    participant I as MovementInput
    participant D as MovementDraftUseCase
    participant R as ReminderQueue
    participant M as CreateMovementUseCase

    U->>I: 108, boletos de cine
    I->>D: createDraft(datos parciales)
    D->>R: programar recordatorios
    D-->>U: /pendiente QWERT, cuenta, alias
    U->>D: /pendiente QWERT, cuenta, Nu
    D->>D: validar captura completa
    D->>M: crear movimiento
    M-->>D: movimiento M4K2Q
    D->>R: cancelar recordatorios
    D-->>U: movimiento registrado
```

### Secuencia: edicion auditada

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as MovementCommand
    participant E as EditMovementUseCase
    participant MS as MovementService
    participant RS as MovementRevisionService

    U->>C: /movimiento M4K2Q, monto, 180
    C->>E: edit(profile, reference, field, value)
    E->>MS: findOwnedMovement(reference)
    MS-->>E: movimiento actual
    E->>E: validar cambio e impacto
    E->>RS: persistir revision anterior
    E->>MS: persistir movimiento corregido
    MS-->>E: nueva version
    E-->>C: antes y ahora
    C-->>U: movimiento actualizado
```

## 16. Secuencia: gasto resuelto por keyword

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as Canal
    participant R as MessageRouter
    participant I as MovementInput
    participant M as CreateMovementUseCase
    participant K as ResolveCategoryUseCase
    participant CS as CategoryService
    participant MS as MovementService

    U->>C: 108, Nu, boletos de cine
    C->>R: IncomingMessageDTO
    R->>I: handle(message)
    I->>I: validar campos
    I->>M: createExpense(input)
    M->>K: resolve(description, context)
    K->>CS: findMatchingKeyword(cine)
    CS-->>K: Entretenimiento / Cine
    K-->>M: categoria confirmada
    M->>MS: persistir movimiento
    MS-->>M: movimiento guardado
    M-->>I: resultado escalar
    I-->>C: gasto registrado y categorizado
    C-->>U: confirmacion
```

## 17. Secuencia: sugerencia de IA pendiente

```mermaid
sequenceDiagram
    actor U as Usuario
    participant M as CreateMovementUseCase
    participant K as ResolveCategoryUseCase
    participant CS as CategoryService
    participant AI as AiService
    participant DB as Persistencia

    U->>M: movimiento validado
    M->>K: resolver categoria
    K->>CS: buscar keywords
    CS-->>K: sin coincidencia
    K->>CS: listar categorias permitidas
    CS-->>K: catalogo
    K->>AI: solicitud estructurada
    AI-->>K: categoryId, keyword, confidence

    alt respuesta valida
        K-->>M: categoria sugerida
        M->>DB: movimiento + pendiente
        DB-->>M: commit
        M-->>U: gasto registrado; aceptar o elegir categoria
    else error de IA
        K-->>M: sin categoria
        M->>DB: movimiento + pendiente
        DB-->>M: commit
        M-->>U: gasto registrado; categoria pendiente
    end
```

## 18. Secuencia: resolver pendiente

```mermaid
sequenceDiagram
    actor U as Usuario
    participant CC as CategorizationCommand
    participant CU as CategorizationUseCase
    participant PS as PendingCategorizationService
    participant CS as CategoryService
    participant MS as MovementService

    U->>CC: /categoria aceptar
    CC->>CU: accept(identity)
    CU->>PS: findOpen(identity)
    PS-->>CU: pendiente y sugerencia
    CU->>MS: asignar categoria y confirmar
    CU->>CS: guardar keyword confirmada
    CU->>PS: marcar resuelto
    CU-->>CC: resultado
    CC-->>U: categoria confirmada
```

Para `/categoria elegir`, el caso de uso busca primero una categoria disponible por
nombre. Para `/categoria sugerir`, vuelve a ejecutar UC-10 con la descripcion
ampliada y actualiza el mismo pendiente.

## 19. Secuencia: transferencia

```mermaid
sequenceDiagram
    actor U as Usuario
    participant I as MovementInput
    participant T as CreateTransferUseCase
    participant AS as AccountService
    participant MS as MovementService

    U->>I: transferencia, 1000, Nu, Ahorro, ahorro mensual
    I->>I: validar formato y tipo explicito
    I->>T: createTransfer(input)
    T->>AS: resolver cuenta origen
    T->>AS: resolver cuenta destino
    AS-->>T: cuentas del mismo perfil
    T->>T: validar origen distinto de destino
    T->>MS: persistir transferencia
    MS-->>T: transferencia guardada
    T-->>U: transferencia registrada
```

La IA no participa en este flujo.

## 20. Secuencia: resumen del periodo

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as SummaryCommand
    participant S as SummaryUseCase
    participant P as PeriodCalculator
    participant E as ExpensesService
    participant B as BudgetService
    participant A as FinancialAnalysisUseCase

    U->>C: /resumen
    C->>S: currentSummary(identity)
    S->>P: calculate(referenceDate, startDay)
    P-->>S: startDate, endDate
    S->>E: listByPeriod(profile, range)
    E-->>S: movimientos
    S->>B: findByPeriod(profile, range)
    B-->>S: presupuesto o ausencia
    S->>A: evaluate(periodContext)
    A-->>S: fotografia y resultados de reglas
    S-->>C: SummaryData
    C-->>U: totales, presupuesto y evaluaciones
```

## 21. Subdominio de analisis financiero

El analisis financiero es un subdominio separado del registro. Consume hechos ya
persistidos y produce evaluaciones; no corrige movimientos ni decide si un nuevo
registro puede guardarse.

```mermaid
flowchart LR
    Movements[Movimientos confirmados]
    Budget[Presupuesto del periodo]
    Accounts[Saldos y cuentas designadas]
    Goals[Metas]
    Obligations[Obligaciones]
    Profile[Contexto del perfil]

    Movements --> Snapshot[Fotografia financiera]
    Budget --> Snapshot
    Accounts --> Snapshot
    Goals --> Snapshot
    Obligations --> Snapshot
    Profile --> Snapshot

    Snapshot --> Rules[Reglas de dominio explicitas]
    Rules --> Results[Resultados explicables]
    Results --> Summary[Resumen]
    Results --> Alerts[Alertas y recomendaciones]
    Results --> History[Comparativos historicos]
```

Reglas de responsabilidad:

- la fotografia agrega y normaliza los datos una sola vez;
- las reglas reciben datos, calculan y devuelven resultados sin efectos laterales;
- cada regla declara los datos que necesita;
- una regla no consulta directamente el chat ni modifica repositorios;
- la capa de presentacion adapta el mismo resultado para Telegram, web o app;
- las recomendaciones explican opciones, pero no ejecutan acciones financieras.

No se implementara inicialmente un motor generico de reglas almacenadas en base de
datos. Cada regla sera una pieza de dominio explicita, versionable y comprobable.

## 22. Modelo conceptual del presupuesto

```text
Plantilla del perfil
  -> inicializa
Presupuesto del periodo
  |- limite total
  |- ahorro minimo
  |- fondo disponible para objetivos
  `- limites por categoria
```

La plantilla representa preferencias para periodos nuevos. El presupuesto del
periodo representa el plan contra el que se evaluan movimientos historicos.

Estados conceptuales:

|Estado|Comportamiento|
|---|---|
|`DRAFT`|Puede prepararse antes del inicio del periodo|
|`ACTIVE`|Puede ajustarse sin afectar otros periodos|
|`CLOSED`|Permanece inmutable para conservar el contexto historico|

Invariantes:

- existe como maximo un presupuesto vigente por perfil y periodo;
- cada limite de categoria usa una categoria de gasto disponible para el perfil;
- un limite por categoria no reemplaza el limite total;
- exceder un limite genera una evaluacion, nunca un rechazo del movimiento;
- los cambios de la plantilla no se propagan retroactivamente;
- si no existe presupuesto, las reglas dependientes declaran datos insuficientes.

La suma de limites por categoria puede ser menor que el limite total para conservar
una reserva no asignada. Si es mayor, el sistema debe advertir la inconsistencia,
pero durante el MVP no bloqueara la configuracion.

## 23. Fotografia y resultado financiero

### Fotografia financiera

La evaluacion construye una fotografia inmutable para una fecha de corte. Debe
distinguir al menos:

- ingresos realizados por naturaleza;
- gastos realizados por categoria y dimensiones;
- transferencias, sin sumarlas como ingreso o gasto;
- aportaciones reales a ahorro y metas;
- presupuesto total y por categoria;
- obligaciones todavia exigibles;
- saldos liquidos designados;
- dias transcurridos y restantes del periodo;
- cantidad de periodos historicos comparables.

Los valores realizados y los proyectados nunca se mezclan en el mismo total sin
identificarlos claramente.

### Contrato del resultado

```text
code              identificador estable de la regla
evaluationState   EVALUATED, INSUFFICIENT_DATA o NOT_APPLICABLE
status            HEALTHY, INFO, WARNING o CRITICAL cuando fue evaluada
observedValue     valor medido
referenceValue    limite, meta o promedio usado
progress          proporcion o porcentaje cuando aplique
explanation       por que se obtuvo el estado
recommendation    siguiente accion sugerida
period            rango evaluado
evaluatedAt       momento de evaluacion
ruleVersion       version de la formula aplicada
```

`FinancialRuleStatus` expresa severidad. `evaluationState` expresa si fue posible
calcular; no tener datos suficientes no debe presentarse como saludable.

Ejemplo:

```text
Codigo: BUDGET_CATEGORY_LIMIT
Estado de evaluacion: EVALUATED
Estado financiero: WARNING
Observado: $1,800
Limite: $2,000
Progreso: 90%
Explicacion: Has consumido el 90% de Alimentacion.
Recomendacion: Te quedan $200 para los proximos 8 dias.
```

## 24. Catalogo inicial de reglas financieras

|Codigo|Calculo o comportamiento|Datos necesarios|
|---|---|---|
|`NET_CASH_FLOW`|ingresos realizados - gastos realizados|Movimientos confirmados del periodo|
|`TOTAL_BUDGET_LIMIT`|gasto / limite total x 100|Presupuesto y gastos|
|`BUDGET_CATEGORY_LIMIT`|gasto de categoria / limite de categoria x 100|Limite y gastos por categoria|
|`AVAILABLE_SAVINGS_CAPACITY`|ingreso base - gastos y obligaciones no duplicadas|Ingresos, gastos y compromisos|
|`SAVINGS_CONTRIBUTION_RATE`|aportaciones reales a ahorro / ingresos realizados x 100|Transferencias designadas e ingresos|
|`EMERGENCY_FUND_COVERAGE`|saldo liquido designado / gasto esencial mensual promedio|Fondo designado e historial esencial|
|`DEBT_BURDEN`|pagos mensuales de deuda / ingreso neto base x 100|Obligaciones e ingresos|
|`ANT_EXPENSE_PATTERN`|gastos pequenos, discrecionales, no planeados y frecuentes|Dimensiones, montos e historial|
|`GOAL_PROGRESS`|monto aportado / monto objetivo x 100|Meta y aportaciones designadas|
|`PERIOD_CLOSE_PROJECTION`|ritmo observado proyectado al cierre|Gastos y avance temporal|
|`CATEGORY_DEVIATION`|gasto actual contra presupuesto y promedio historico|Presupuesto y periodos comparables|

### Reglas de calculo

#### Flujo, capacidad y ahorro

`NET_CASH_FLOW` mide el excedente realizado, pero no demuestra que ese excedente
haya sido ahorrado. Por eso se separa de `SAVINGS_CONTRIBUTION_RATE`, que considera
transferencias reales hacia cuentas o metas designadas.

`AVAILABLE_SAVINGS_CAPACITY` debe evitar el doble conteo: si un pago obligatorio ya
forma parte de los gastos, no vuelve a restarse. Para proyecciones sostenibles se
priorizan ingresos garantizados; ingresos esperados y extraordinarios se muestran
por separado.

Si el ingreso realizado es cero, las reglas porcentuales no dividen entre cero:
declaran `NOT_APPLICABLE` o explican el deficit como valor absoluto.

#### Presupuesto

Los limites son blandos. Como politica inicial, acercarse al limite puede producir
`INFO` o `WARNING`, y superarlo puede producir `CRITICAL`. Los umbrales exactos se
configuraran como politica de dominio y siempre se mostraran en la explicacion.

#### Fondo de emergencia

La referencia educativa inicial es una cobertura de entre tres y seis meses. El
producto usara gasto esencial promedio y saldos liquidos designados como politica
propia; el objetivo concreto sera configurable por perfil.

#### Deuda

La carga de deuda se compara con ingreso neto base, no con bonos ocasionales. Como
referencia preventiva inicial, 35% puede producir `WARNING` y 40% `CRITICAL`. Estos
umbrales son orientativos y configurables, no una autorizacion para contratar
deuda.

#### Gasto hormiga

No es una categoria. Es un patron derivado que necesita un umbral pequeno relativo
al perfil, dimensiones discrecional y no planeada, y repeticion dentro de una
ventana temporal. Un solo gasto pequeno no es suficiente.

#### Proyeccion de cierre

La primera version puede usar una proyeccion lineal por dias transcurridos, pero la
explicacion debe declarar el metodo. Posteriormente incorporara obligaciones fijas
pendientes para evitar subestimar el cierre.

#### Desviacion historica

La comparacion requiere al menos tres periodos cerrados comparables. Con menos
historial devuelve `INSUFFICIENT_DATA` en lugar de inventar una tendencia.

Referencias educativas:

- [CONDUSEF: fondo de emergencia](https://revista.condusef.gob.mx/ahorro-general/2024/09/fondo-de-emergencia/)
- [CONDUSEF: capacidad de endeudamiento](https://www.condusef.gob.mx/?idc=2488&idcat=3&p=contenido)
- [CONDUSEF: capacidad de pago del credito](https://webappsos.condusef.gob.mx/EducaTuCartera/credito.html)
- [CONDUSEF: presupuesto 50/30/20](https://revista.condusef.gob.mx/usuario-inteligente/economia-joven/2023/11/que-no-te-acechen-las-deudas/)

La plantilla 50/30/20 puede ofrecerse como punto de partida opcional. Nunca se
impone sobre un presupuesto personalizado ni se presenta como diagnostico.

## 25. Secuencia: evaluar el periodo

```mermaid
sequenceDiagram
    actor U as Usuario
    participant C as Canal
    participant A as FinancialAnalysisUseCase
    participant P as PeriodCalculator
    participant Q as Servicios de consulta
    participant S as FinancialSnapshotBuilder
    participant R as Reglas financieras

    U->>C: consultar estado financiero
    C->>A: evaluate(profile, referenceDate)
    A->>P: calculate(referenceDate, startDay)
    P-->>A: rango del periodo
    A->>Q: movimientos, presupuesto y contexto
    Q-->>A: datos disponibles
    A->>S: build(context)
    S-->>A: fotografia inmutable
    A->>R: evaluate(snapshot)
    R-->>A: resultados explicables
    A-->>C: resumen y evaluaciones
    C-->>U: hechos, alertas y recomendaciones
```

La consulta puede ejecutarse repetidamente sin cambiar el estado financiero. Una
regla nueva se agrega como una evaluacion de dominio y no obliga a modificar las
reglas existentes.

## 26. Mapa conceptual de informacion

```mermaid
flowchart TB
    Identity[Identidad y acceso]
    Ledger[Registro financiero]
    Classification[Clasificacion]
    Planning[Planeacion por periodo]
    Analysis[Analisis financiero]
    Interaction[Interaccion inteligente]

    Identity --> User[Usuario]
    Identity --> Channel[Identidad de canal]
    Identity --> Profile[Perfil financiero]

    Profile --> Ledger
    Ledger --> Account[Cuenta]
    Ledger --> Movement[Movimiento]
    Ledger --> Draft[Captura CREATE o UPDATE]
    Ledger --> Revision[Revision de movimiento]
    Draft --> Reminder[Cola generica de notificaciones]
    Draft --> Movement
    Movement --> Revision

    Movement --> Classification
    Classification --> Category[Categoria y subcategoria]
    Classification --> Keyword[Keyword confirmada]
    Classification --> Pending[Categorizacion pendiente]
    Classification --> Dimensions[Dimensiones financieras]

    Profile --> Planning
    Planning --> Template[Plantilla de presupuesto]
    Planning --> PeriodBudget[Presupuesto del periodo]
    Planning --> CategoryLimit[Limites por categoria]
    Planning --> Goal[Metas]
    Planning --> Obligation[Obligaciones]

    Movement --> Analysis
    Planning --> Analysis
    Analysis --> Snapshot[Fotografia financiera]
    Snapshot --> RuleResult[Resultados de reglas]
    RuleResult --> DerivedTag[Etiquetas derivadas]

    Profile --> Interaction
    Interaction --> MediaCandidate[Candidato multimodal transitorio]
    MediaCandidate --> SuggestedText[Texto sugerido]
    SuggestedText -. accion explicita del usuario .-> TextFlow[Flujo textual]
    TextFlow --> Movement
    TextFlow --> Draft
    Interaction --> Assistant[Asistente financiero]
    Profile --> Preference[Preferencias confirmadas]
    Preference --> Assistant
    Assistant --> Analysis
```

Este mapa delimita conceptos y flujos de informacion. Las entidades,
cardinalidades, claves y restricciones se desarrollan en
[`entity_relationship_model.md`](entity_relationship_model.md), sin mezclar
decisiones fisicas prematuras.

## 27. Limites transaccionales

Las llamadas externas a OpenAI no deben mantener una transaccion de base de datos
abierta.

Direccion objetivo:

```text
consultar contexto
  -> resolver keyword o IA
  -> abrir transaccion corta
  -> guardar movimiento
  -> guardar keyword o pendiente
  -> commit
```

La persistencia de movimiento y, cuando correspondan, keyword confirmada o
pendiente debe ser atomica. Si una parte falla, ninguna debe quedar guardada de
forma parcial.

Completar una captura `CREATE` guarda el movimiento, marca el draft `COMPLETED` y
cancela recordatorios futuros en una sola transaccion. Una falla conserva el draft
`OPEN` y no deja un movimiento parcial.

Completar una captura `UPDATE` guarda primero la revision, aplica la correccion,
incrementa la version, marca el draft `COMPLETED` y cancela recordatorios. Una falla
mantiene vigente la version original.

## 28. Seguridad y privacidad

- Un identificador de Telegram identifica un canal; no sustituye autenticacion web.
- Toda consulta valida propiedad del perfil antes de acceder a datos.
- Un canal solo opera sobre su perfil activo autorizado.
- No se registran prompts, respuestas completas de IA ni secretos.
- `OPENAI_API_KEY` y `TELEGRAM_BOT_TOKEN` provienen del entorno.
- OpenAI recibe solo el contexto minimo necesario para clasificar.
- Los ultimos cuatro digitos de una tarjeta son referencia, no autenticacion.
- Los datos de perfiles distintos nunca se combinan en consultas o prompts.
- Los codigos cortos de drafts y movimientos son referencias, no autorizacion.
- Un recordatorio no incluye monto, descripcion, cuenta ni categoria.
- Toda edicion registra quien la realizo y valida nuevamente la propiedad.
- Imagenes y audios se validan por tipo, tamano y contenido antes de procesarse.
- Se eliminan metadatos y archivos temporales conforme a una retencion minima.
- No se crean huellas de voz ni se usa audio como autenticacion.
- Prompts, transcripciones, imagenes y respuestas completas no se escriben en logs.
- El proveedor de IA recibe solo contexto minimo para la tarea concreta.
- El asistente usa herramientas permitidas con autorizacion por cada invocacion.
- El contenido web no puede cambiar instrucciones, permisos o herramientas.
- Consultas web nunca contienen datos personales o financieros del usuario.
- Preferencias y memoria permitida son visibles, revocables y eliminables.
- Uso, costo, latencia y errores de IA se auditan sin guardar contenido sensible.

## 29. Direccion por fases

```mermaid
flowchart LR
    B1[Base 1\nRegistro completo]
    B2[Base 2\nCapturas y correcciones]
    B3[Base 3\nCategorizacion pendiente]
    B4[Base 4\nCategorias jerarquicas]
    B5[Base 5\nIngresos y transferencias]

    P1[Plataforma\nWeb y canales autorizados]

    F1[Finanzas 1\nDimensiones]
    F2[Finanzas 2\nPresupuesto por periodo]
    F3[Finanzas 3\nFlujo, ahorro y proyeccion]
    F4[Finanzas 4\nFondo y metas]
    F5[Finanzas 5\nDeudas y tarjetas]
    F6[Finanzas 6\nPatrones e historial]

    X1[Futuro 1\nImagen y audio]
    X2[Futuro 2\nAsistente financiero]
    X3[Futuro 3\nWeb limitada]

    B1 --> B2 --> B3 --> B4 --> B5
    B1 --> P1
    B5 --> F1 --> F2 --> F3 --> F4 --> F5 --> F6
    B2 --> X1
    F3 --> X2 --> X3
```

La seguridad de plataforma puede avanzar en paralelo, pero ningun canal nuevo debe
evitar el aislamiento por usuario y perfil.

### Validacion del MVP

El MVP no incluye imagenes, audio, asistente conversacional, memoria ni busqueda
web. Debe demostrar que el nucleo puede sostener el producto antes de aumentar
costo y superficie de seguridad.

Senales que se deben medir:

- usuarios que completan su primer movimiento;
- tiempo y cantidad de pasos para registrar;
- porcentaje de entradas validas, drafts y drafts resueltos;
- correcciones y categorizaciones pendientes;
- movimientos por usuario activo y retencion de uso;
- latencia, errores y disponibilidad del flujo principal;
- costo de IA por usuario activo;
- cobertura de pruebas y facilidad para cambiar reglas sin duplicarlas.

Una capacidad futura se incorpora solo si mejora retencion, utilidad o eficiencia
sin deteriorar seguridad, costo sostenible y mantenibilidad.

### Base 1: registro completo de gastos

- conectar `MovementInputService` con `CreateMovementUseCase`;
- distinguir movimiento claro, incompleto y texto no financiero;
- devolver un resultado escalar;
- guardar gasto confirmado o pendiente;
- responder de forma clara;
- importar anotaciones iniciales por texto multilinea con vista previa;
- probar el flujo sin llamadas reales a OpenAI.

### Base 2: capturas, correcciones y recordatorios

- crear drafts `CREATE` y `UPDATE` con codigo corto;
- implementar `/pendientes` y `/pendiente` sin estado conversacional implicito;
- permitir varias capturas sin bloquear nuevos registros;
- agregar referencia publica y edicion de movimientos;
- guardar revisiones y anulaciones logicas;
- programar recordatorios persistentes con frecuencia limitada;
- completar cada operacion con limites transaccionales atomicos.

### Base 3: categorizacion pendiente y aprendizaje

- completar `/categoria aceptar`;
- completar `/categoria elegir`;
- completar `/categoria sugerir`;
- actualizar movimiento y pendiente atomicamente;
- aprender keywords solo despues de confirmacion humana.

### Base 4: categorias jerarquicas

- agregar tipo, padre y estado activo;
- crear catalogo inicial mediante migracion;
- limitar jerarquia a dos niveles;
- filtrar catalogos y keywords por tipo;
- agregar rollup de subcategoria a categoria principal.

### Base 5: ingresos y transferencias

- definir sintaxis explicita de ingreso;
- agregar `TRANSFER` a `MovementType`;
- modelar cuenta destino;
- excluir transferencias de totales;
- tratar ahorro y pago de tarjeta como transferencias.

La infraestructura de `TRANSFER` se adelanta al MVP solo para soportar la
importacion inicial. El ingreso y la interfaz general de transferencias pueden
seguir evolucionando en esta base.

### Plataforma: web y autorizacion de canales

- autenticar usuarios en web;
- administrar perfiles desde web;
- vincular canales con tokens temporales;
- dejar `/start` como validacion y bienvenida, no como autorizacion implicita.

### Finanzas 1: dimensiones del movimiento

- incorporar necesidad y variabilidad;
- incorporar planificacion y frecuencia cuando exista contexto suficiente;
- distinguir ingresos garantizados, esperados y extraordinarios;
- permitir `UNKNOWN` y correccion del usuario;
- probar que las dimensiones son independientes de categoria y etiquetas.

### Finanzas 2: presupuesto por periodo

- separar plantilla del perfil y presupuesto historico;
- crear limite total, ahorro minimo y fondo para objetivos;
- agregar limites opcionales por categoria;
- conservar presupuestos de periodos cerrados;
- advertir inconsistencias sin bloquear movimientos.

### Finanzas 3: flujo, ahorro y proyeccion

- construir la fotografia financiera;
- calcular flujo neto y cumplimiento de presupuesto;
- separar excedente de aportacion real al ahorro;
- proyectar cierre con un metodo explicado;
- devolver resultados con estado de evaluacion y severidad.

### Finanzas 4: fondo de emergencia y metas

- designar saldos que respaldan cada meta;
- calcular progreso sin contar transferencias como gasto;
- medir cobertura del fondo contra gasto esencial promedio;
- permitir objetivos personalizados en lugar de imponer una plantilla general.

### Finanzas 5: deudas y tarjetas

- modelar obligaciones y pagos exigibles;
- diferenciar pago de principal, intereses y comisiones;
- calcular carga de deuda sin doble conteo;
- comparar compromisos recurrentes con ingreso base.

### Finanzas 6: patrones e historial

- comparar periodos;
- detectar gastos hormiga e impulsivos con evidencia suficiente;
- mejorar proyecciones con compromisos futuros;
- separar etiquetas calculadas de dimensiones confirmadas;
- generar recomendaciones historicas explicables.

### Futuro 1: imagen y audio

- validar archivos y procesarlos con retencion minima;
- extraer candidatos sin crear movimientos o drafts;
- generar texto canonico listo para copiar y editar;
- advertir duplicados probables;
- eliminar archivos y transcripciones temporales;
- medir si reduce tiempo y abandono frente al texto manual.

### Futuro 2: asistente financiero

- resolver intencion entre registro, consulta y fuera de alcance;
- definir personalidad y politicas de respuesta;
- ofrecer herramientas de consulta con permisos explicitos;
- separar hechos, calculos y recomendaciones;
- agregar preferencias confirmadas y eliminables;
- auditar costo y uso sin conservar contenido sensible.

### Futuro 3: investigacion web limitada

- mantener busqueda desactivada por defecto;
- definir fuentes y temas permitidos;
- aislar por completo datos personales de consultas externas;
- resistir instrucciones maliciosas dentro del contenido;
- citar fuente y fecha;
- imponer limites de costo, frecuencia y tiempo.

## 30. Decisiones abiertas

Estas decisiones deben resolverse en este documento antes de implementarse:

1. Si `MovementPurpose` aporta informacion distinta al perfil y categoria.
2. La sintaxis final para ingreso; transferencia usa inicialmente
   `origen -> destino`.
3. La regla para dias de inicio que no existen en todos los meses.
4. El catalogo inicial y las descripciones de cada categoria.
5. Si una categoria personalizada puede usar como padre una categoria global.
6. Si una correccion humana reemplaza, desactiva o complementa una keyword previa.
7. Que dimensiones tienen valores predeterminados por categoria y cuales requieren
   siempre contexto del movimiento.
8. Si una modificacion al presupuesto activo requiere historial de revisiones.
9. Como designar cuentas y saldos que respaldan ahorro, emergencia y metas.
10. Como representar obligaciones futuras sin confundirlas con gastos realizados.
11. Como representar contablemente pagos de credito y saldos de cuentas.
12. Si las etiquetas derivadas se calculan, persisten o requieren confirmacion.
13. Como versionar resultados cuando cambie una formula financiera.
14. Cuando se introduce una migracion formal de esquema y datos.
15. La expiracion y retencion de capturas incompletas.
16. La cadencia, limite y horario silencioso de recordatorios.
17. La representacion fisica de snapshots de revisiones.
18. La politica de confirmacion para corregir periodos cerrados.
19. Tipos, tamano, duracion y retencion exacta de imagenes y audios.
20. Proveedores y condiciones de privacidad para vision y transcripcion.
21. Politica de deteccion de duplicados multimodales.
22. Personalidad, tono y limites de recomendaciones del asistente.
23. Catalogo inicial de herramientas permitidas para el asistente.
24. Preferencias que pueden persistirse y su tiempo de retencion.
25. Dominios, temas y limites permitidos para busqueda web.
26. Umbrales de sostenibilidad y retencion que habilitan cada fase futura.

## 31. Criterios para aceptar una fase

Una fase se considera completa cuando:

- su flujo principal funciona de extremo a extremo;
- sus alternativas no dejan datos parciales;
- tiene respuestas comprensibles para el usuario;
- registra en cuanto los datos minimos son claros;
- no bloquea por categorizacion, dimensiones, etiquetas o IA;
- ante datos incompletos, no persiste y solicita una aclaracion concreta;
- no vuelve a solicitar informacion que ya fue interpretada correctamente;
- valida aislamiento por usuario y perfil;
- tiene pruebas sin depender de Telegram u OpenAI reales;
- sus diagramas y casos de uso coinciden con el codigo;
- sus formulas tienen casos limite y datos insuficientes documentados;
- sus recomendaciones explican la evidencia usada;
- no obliga a implementar anticipadamente una fase posterior.

## 32. Regla para nuevos cambios

Antes de agregar una entidad, servicio, comando o integracion se debe responder:

1. Que caso de uso habilita.
2. Que actor lo inicia.
3. Cuales son sus precondiciones.
4. Que reglas del dominio protege.
5. Que datos modifica.
6. Que ocurre cuando falla.
7. En que fase esta aprobado.

Si una propuesta no puede responder estas preguntas, todavia no esta lista para
convertirse en codigo.

## 33. Diagrama entidad-relacion

El modelo logico aprobado se desarrolla en
[`entity_relationship_model.md`](entity_relationship_model.md). Traduce estos
conceptos a entidades, relaciones y cardinalidades sin ordenar que todas las fases
se implementen al mismo tiempo.

Resuelve, en este orden:

1. identidad, usuario y multiples perfiles;
2. cuentas y movimientos de los tres tipos;
3. categorias, jerarquia, keywords y pendientes;
4. dimensiones financieras de movimientos e ingresos;
5. plantilla, periodo, presupuesto y limites por categoria;
6. metas, fondos y obligaciones;
7. evidencia y resultados de reglas que realmente deban persistirse.

El modelado distingue entre:

- entidades transaccionales que deben conservar historia;
- configuraciones editables;
- valores calculados que no necesitan tabla;
- resultados que solo se persisten si existe una necesidad de auditoria o
  comparacion historica.

## 34. Casos de uso y flujos

El comportamiento operativo canonico se desarrolla en
[`use_cases_and_flows.md`](use_cases_and_flows.md). Incluye routing universal,
registro textual, drafts, correcciones, imagen, audio, asistente financiero,
busqueda web limitada, seguridad y trazabilidad hacia el ER.
