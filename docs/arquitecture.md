## Resumen de la decisión

El proyecto usa **Layered Architecture** (arquitectura por capas) como base, con el **patrón Adapter** aplicado específicamente en los bordes de canales (Telegram ahora, WhatsApp después). No es Onion, Clean ni Hexagonal puro — es la combinación pragmática que mejor encaja con el nivel actual del proyecto y del aprendizaje.

## Las capas (de afuera hacia adentro)

```
controller  →  service  →  repository  →  entity
                  ↑
                dto / exception (transversales, no son una capa más)
```

### `entity`

**Qué es**: clases anotadas con `@Entity` que representan exactamente una tabla de la base de datos.

**Regla**: no contienen lógica de negocio compleja. Pueden tener métodos simples de ciclo de vida (`@PrePersist`, `@PreUpdate`) pero no deberían calcular reglas financieras, validar formato de mensajes, etc. — eso vive en `service`.

**Ejemplo de lo que SÍ va aquí**: `User`, `Account`, `Movement`, `Category`.

**Ejemplo de lo que NO va aquí**: un método `calcularDisponible()` que suma/resta movimientos — eso es lógica de negocio, va en un `service`.

### `repository`

**Qué es**: interfaces que extienden `JpaRepository<Entidad, TipoId>`. Dan acceso a la base de datos (CRUD) sin que tengas que escribir SQL a mano, salvo consultas específicas.

**Regla**: no tienen lógica de negocio, solo acceso a datos. Si necesitas una consulta específica (ej. "todos los movimientos de un usuario en un rango de fechas"), se declara aquí como método, pero la _decisión_ de cuándo usarla vive en el `service`.

```java
public interface MovementRepository extends JpaRepository<Movement, Long> {
    List<Movement> findByUserIdAndMovementDateBetween(Long userId, LocalDate start, LocalDate end);
}
```

### `service`

**Qué es**: la capa donde vive toda la lógica de negocio real — parseo de mensajes, inferencia de categorías, cálculo de periodos, validaciones, orquestación de varios repositorios.

**Regla**: un `service` puede llamar a uno o varios `repository`. Un `service` **no debería** saber nada de HTTP, JSON de Telegram, ni de cómo se presenta la respuesta al usuario — eso es responsabilidad del `controller`.

**Ejemplos en el proyecto**: `MovementParserService`, `AccountResolverService`, `CategoryInferenceService`, `MovementService`, `PeriodCalculatorService`, `MessageIngestionService`.

### `controller`

**Qué es**: el punto de entrada que recibe peticiones externas (HTTP, webhooks) y las traduce a algo que el `service` entiende.

**Regla**: lo más delgado posible. Su trabajo es: recibir, traducir a DTO, llamar al service correspondiente, traducir la respuesta de vuelta al formato que espera quien lo llamó (JSON para una API REST, texto plano para Telegram, etc.). No debería tener lógica de negocio dentro.

```java
@RestController
@RequestMapping("/webhook/telegram")
public class TelegramWebhookController {

    private final MessageIngestionService ingestionService;

    @PostMapping
    public ResponseEntity<String> receive(@RequestBody TelegramDTOs.TelegramUpdateDTO update) {
        ChatDTOs.IncomingMessageDTO dto = new ChatDTOs.IncomingMessageDTO(
            Channel.TELEGRAM,
            update.getChatId(),
            update.getText(),
            false
        );
        MovementResultDTO result = ingestionService.process(dto);
        return ResponseEntity.ok(result.getConfirmationMessage());
    }
}
```

### `dto` (transversal, no es una capa en el flujo)

**Qué es**: objetos simples que representan la forma de los datos que entran o salen del sistema, sin ser entidades de base de datos.

**Por qué existen**: para no exponer directamente tus `@Entity` hacia afuera (ni recibirlas directamente desde afuera). Si tu entidad `Movement` cambia internamente (agregas una columna), no quieres que eso rompa automáticamente el contrato con Telegram o con un futuro frontend.

**Ejemplos**: `IncomingMessageDTO` (lo que llega de cualquier canal), `MovementResultDTO` (lo que se responde tras procesar un movimiento).

### `exception` (transversal)

**Qué es**: excepciones propias del dominio (`AccountNotFoundException`, `InvalidFormatException`) más un manejador centralizado (`@ControllerAdvice`) que las traduce a respuestas claras.

**Por qué importa**: en vez de que cada `service` decida cómo mostrar un error, lanza una excepción específica y un solo lugar (`GlobalExceptionHandler`) decide cómo se ve esa respuesta hacia afuera — consistente en todo el proyecto.

```java
public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String alias) {
        super("No reconozco la cuenta: " + alias);
    }
}
```

## La regla de oro: dirección de las dependencias

```
controller  →  service  →  repository  →  entity
```

Las flechas solo van hacia adentro. Consecuencias prácticas:

- Un `controller` puede inyectar un `service`. Un `service` **nunca** debe inyectar ni conocer un `controller`.
- Un `service` puede inyectar un `repository`. Un `repository` **nunca** debe conocer qué `service` lo usa.
- Una `entity` no inyecta nada de las capas de arriba — es la más "pasiva" de todas.

Si alguna vez te encuentras escribiendo código donde una capa de "abajo" necesita llamar a una de "arriba", es una señal de que algo está mal ubicado — casi siempre significa que ese código debería estar en una capa más arriba.

## El patrón Adapter (canales de entrada y salida)

Esta es la única parte del proyecto que **no** sigue el flujo lineal de capas — porque el problema que resuelve es distinto: "múltiples canales externos hablan formatos distintos, pero todos deben entrar y salir por contratos comunes".

```
TelegramWebhookController   ──┐
                                ├──>  IncomingMessageDTO  ──>  ChatInboundService  ──>  MessageRouterService
WhatsAppWebhookController   ──┘         (formato común)         (no sabe de canales)
        (futuro)
```

```
MessageSenderService  ──>  TelegramMessageSenderService  ──>  Telegram API
                       └─>  WhatsAppMessageSenderService  ──>  WhatsApp API
                              (futuro)
```

**Regla del patrón**: cada controlador de canal es responsable únicamente de traducir su formato externo (JSON de Telegram, JSON de WhatsApp Business API, lo que sea) a un `IncomingMessageDTO` genérico. Todo lo que pasa después de ese punto (`ChatInboundService`, `MessageRouterService` y los servicios que llama) no debe conocer el JSON externo.

Para salida, `MessageSenderService` es el contrato común. Cada adapter concreto (`TelegramMessageSenderService`, futuro `WhatsAppMessageSenderService`) decide cómo enviar el texto por su canal.

**Por qué se aisló justo aquí y no en otro lado**: porque es el único punto del proyecto donde sabes, desde el diseño, que vas a tener múltiples implementaciones reales en el futuro cercano (Telegram ahora, WhatsApp después). En el resto del proyecto (base de datos, lógica financiera) no hay esa variabilidad esperada, así que no se sobre-diseña con abstracciones que no se van a usar.

## Cómo decidir en qué capa va algo nuevo (guía rápida)

Cuando no estés seguro dónde poner una clase nueva, hazte estas preguntas en orden:

1. **¿Representa una tabla de la base de datos?** → `entity`
2. **¿Es solo acceso a datos (consultas, guardar, borrar)?** → `repository`
3. **¿Es lógica de negocio (cálculos, validaciones, reglas, orquestar varios repositorios)?** → `service`
4. **¿Recibe una petición externa (HTTP, webhook) o responde a una?** → `controller`
5. **¿Es solo una "forma de datos" para comunicarse hacia afuera, sin comportamiento?** → `dto`
6. **¿Representa un error específico del negocio?** → `exception`

## Por qué no se eligió Hexagonal/Clean/Onion para todo el proyecto

No es que esas arquitecturas sean "mejores" o "peores" — resuelven un problema distinto al que tienes ahora:

- Se justifican cuando necesitas que la lógica de negocio sea **completamente independiente de la tecnología de infraestructura** (ej. poder cambiar de Postgres a MongoDB sin tocar el `service`, o testear toda la lógica sin levantar una base de datos real).
- Tu proyecto tiene una tecnología de infraestructura fija (Postgres) y no hay una necesidad real, ahora, de abstraerla detrás de interfaces propias — eso sería complejidad sin beneficio inmediato.
- Layered Architecture es además el patrón que usa la mayoría de tutoriales y cursos de Spring Boot, lo cual te ayuda a seguir el material del curso sin traducir conceptos constantemente.

Si en el futuro el proyecto crece y empiezas a sentir dolor real (querer testear lógica de negocio sin base de datos, querer cambiar de motor de BD, equipos grandes trabajando en paralelo), esa es la señal natural para evolucionar hacia Hexagonal — no antes.

## Checklist al implementar cada pieza nueva

- [ ] ¿La clase está en el paquete correcto según la guía rápida de arriba?
- [ ] ¿Respeta la dirección de dependencias (nunca hacia "arriba")?
- [ ] Si es un `service`, ¿no tiene ninguna referencia a HTTP, JSON externo, ni anotaciones de controlador?
- [ ] Si es un `controller`, ¿es lo más delgado posible (recibe, traduce a DTO, delega, traduce respuesta)?
- [ ] Si es algo relacionado a canales (Telegram/WhatsApp), ¿pasa por `IncomingMessageDTO` antes de llegar a la lógica común?
- [ ] Si envía mensajes a un canal externo, ¿pasa por `MessageSenderService` o un adapter outbound específico?
