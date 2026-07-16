# Event Bus interno

Este documento explica el `EventBus` interno del proyecto usando el caso de `/start`.

## Idea principal

Un comando no debería conocer directamente todos los servicios de negocio que necesita una acción.

En vez de hacer esto:

```text
StartCommand -> LoginService
```

usamos esto:

```text
StartCommand -> InternalEventBus -> StartRequestedEventHandler -> LoginService
```

La diferencia es importante:

- El comando solo interpreta la intención del usuario.
- El evento representa lo que el usuario quiere hacer.
- El handler ejecuta la lógica usando los services necesarios.
- El service mantiene la lógica de negocio y persistencia.

## Por qué existe

`StartCommand` recibe el comando `/start`, pero registrar o recuperar un usuario no es responsabilidad del comando.

El comando debe mantenerse delgado:

```text
Usuario escribió /start
  -> publico un evento StartRequestedEvent
  -> recibo una respuesta para enviar al usuario
```

La lógica real queda fuera:

```text
StartRequestedEventHandler
  -> convierte el canal a Channel
  -> llama LoginService.loginOrRegister(...)
  -> si el usuario es nuevo, pide la configuración inicial
  -> si el usuario ya existe pero tiene setup pendiente, vuelve a pedir la configuración inicial
  -> si el usuario ya existe y no tiene pendiente, saluda de vuelta
```

## Piezas del patrón

### `InternalEvent<R>`

Es una interfaz marca.

Dice: "esto es un evento interno y cuando se procese devuelve algo de tipo `R`".

Ejemplo:

```java
public record StartRequestedEvent(String channel, String externalUserId)
        implements InternalEvent<String> {
}
```

Ese evento devuelve un `String`, porque el comando necesita responder texto al usuario.

### `InternalEventHandler<E, R>`

Es el contrato para procesar un evento.

```java
public interface InternalEventHandler<E extends InternalEvent<R>, R> {
    Class<E> eventType();

    R handle(E event);
}
```

Cada handler dice qué evento maneja con `eventType()` y ejecuta la acción con `handle(...)`.

### `InternalEventBus`

Es el enrutador interno.

Spring le entrega todos los handlers disponibles y el bus los guarda en un mapa:

```text
tipo de evento -> handler
```

Cuando alguien publica:

```java
eventBus.publish(new StartRequestedEvent(channel, externalUserId));
```

el bus busca el handler de `StartRequestedEvent`, lo ejecuta y devuelve la respuesta.

## Flujo de `/start`

```text
Telegram
  -> Webhook
  -> IncomingMessageDTO
  -> ChatInboundService
  -> MessageRouterService
  -> ChatCommandFactory
  -> StartCommand
  -> InternalEventBus.publish(StartRequestedEvent)
  -> StartRequestedEventHandler
  -> LoginService
  -> ProfileService [solo para revisar si hay setup inicial pendiente]
  -> respuesta de texto
```

Si `/start` creó un usuario nuevo, `LoginService` deja su `UserChannelIdentity.pendingAction` en `INITIAL_PROFILE_SETUP`.
Eso permite saber que el perfil inicial sigue pendiente sin bloquear el flujo normal de mensajes.

La configuración se completa explícitamente con `/perfil config`.

```text
Usuario responde:
/perfil config Diego, 15, 12000, 3000

ChatCommandFactory
  -> ProfileCommand
  -> ProfileService.configureInitialProfile(...)
  -> limpia pendingAction
```

## Regla práctica

Usa esta regla:

```text
Command = interpreta mensaje
Event = datos mínimos de la intención
Handler = orquesta services
Service = lógica de negocio y persistencia
```

Si el comando pertenece claramente a una entidad o servicio del dominio, puede llamar ese service directo.
Por ejemplo, `ProfileCommand` llama a `ProfileService` porque sus subcomandos administran el perfil.

## Cuándo usarlo

Úsalo cuando el comando no pertenece claramente a un solo service o cuando conviene separar una intención transversal.

- `/start`

Ejemplos futuros:

```text
MovementRegisterRequestedEvent
SummaryRequestedEvent
```

## Cuándo no usarlo

No hace falta para respuestas completamente estáticas.

Por ejemplo, `/ayuda` puede seguir devolviendo texto directo porque no necesita persistencia ni consultar servicios.

## Cuidado

El Event Bus no reemplaza los services.

Solo evita que los comandos dependan directamente de ellos. La lógica real sigue viviendo en services como `LoginService`, `AccountService`, `MovementService`, etc.

Si un handler empieza a crecer demasiado, la solución no es meter lógica en el comando, sino mover esa lógica a un service y dejar el handler como orquestador.
