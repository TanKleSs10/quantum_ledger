# Flujo de chat actual

Este flujo cubre el MVP actual para Telegram. La idea es mantener el controlador del webhook delgado, separar la entrada del procesamiento, y dejar la salida en un sender específico del canal.

## Estructura

```text
controller/
  Webhook.java

dto/
  IncomingMessageDTO.java
  TelegramUpdateDTO.java
  TelegramMessageDTO.java
  TelegramChatDTO.java
  TelegramEntityDTO.java

service/
  inbound/
    ChatInboundService.java
  outbound/
    MessageSenderService.java
    TelegramMessageSenderService.java
  MessageRouterService.java
  command/
    ChatCommand.java
    ChatCommandFactory.java
    StartCommand.java
```

## Entrada

```text
Telegram webhook
  -> Webhook.receive()
  -> IncomingMessageDTO
  -> ChatInboundService.receive()
  -> MessageRouterService.route()
```

`Webhook` es el adapter de entrada de Telegram. Es el único punto que recibe `TelegramUpdateDTO` y extrae:

- `channel`: `TELEGRAM`
- `externalUserId`: `chat.id`
- `rawText`: `message.text`
- `isCommand`: si Telegram marcó una entity `bot_command`

Después de construir `IncomingMessageDTO`, el resto del flujo ya no necesita conocer el JSON de Telegram.

## Routing

`ChatInboundService` recibe el `IncomingMessageDTO` y delega al `MessageRouterService`.

`MessageRouterService` decide qué hacer con el mensaje:

- Si el texto viene vacío, responde `Mensaje vacío.`
- Si es comando, usa `ChatCommandFactory`
- Si es texto normal, por ahora regresa el texto limpio

Cuando un comando necesita ejecutar una acción de negocio, el comando puede publicar un evento interno usando `InternalEventBus`.
Por ejemplo, `/start` publica `StartRequestedEvent`; su handler usa `LoginService` para registrar o recuperar al usuario.
La explicación completa está en `docs/event_bus.md`.

## Salida

```text
Mensaje resuelto
  -> MessageSenderService
  -> TelegramMessageSenderService
  -> Telegram API sendMessage
```

`MessageSenderService` es el contrato de salida. `TelegramMessageSenderService` es el adapter concreto que sabe llamar a la API de Telegram.

El controller llama al sender con:

```java
messageSenderService.send(in.channel(), in.externalUserId(), response);
```

Por ahora existe un solo sender real: Telegram. Si después entra WhatsApp, se agrega otro sender específico del canal.

## Manejo de errores

Si falla el procesamiento después de construir `IncomingMessageDTO`, `Webhook` envía un mensaje genérico de error usando el mismo `MessageSenderService`.

Si falla antes de construir `IncomingMessageDTO`, no hay `externalUserId` confiable para responder al usuario, así que el webhook solo registra el error y devuelve `fail`.

## Flujo completo

```text
POST /webhook/telegram
  -> Webhook.toIncomingMessage(update)
  -> ChatInboundService.receive(in)
  -> MessageRouterService.route(in)
  -> ChatCommandFactory.resolve(text) [si es comando]
  -> ChatCommand.execute(in) [si es comando]
  -> InternalEventBus.publish(event) [si el comando dispara una acción de negocio]
  -> MessageSenderService.send(channel, externalUserId, response)
  -> TelegramMessageSenderService.send(...)
```

## Reglas

- `Webhook` puede conocer `TelegramUpdateDTO`.
- `ChatInboundService` no debe conocer `TelegramUpdateDTO`; solo recibe `IncomingMessageDTO`.
- `MessageRouterService` no debe saber cómo se responde al usuario.
- Los comandos deben mantenerse delgados: interpretan el mensaje y, si hay lógica de negocio, publican un evento interno.
- `TelegramMessageSenderService` es el único código que debe llamar a la API de Telegram para enviar mensajes.
- No se usa `MessageDispatcherService`; la salida pasa por `MessageSenderService`.
