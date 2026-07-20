# ADR-0006: Multimedia y asistente tienen limites estrictos

## Estado

Aceptado para fases posteriores al MVP.

## Contexto

Imagenes, audios y conversacion pueden reducir friccion, pero amplian costo,
privacidad y riesgo de ejecutar inferencias equivocadas.

## Decision

Imagen y audio se procesan temporalmente y devuelven texto canonico listo para
copiar y editar. No crean movimientos, drafts o memoria.

El asistente solo atiende finanzas del perfil autorizado mediante herramientas
permitidas. No tiene SQL libre y confirma toda mutacion. La busqueda web esta
desactivada por defecto, usa consultas despersonalizadas y fuentes limitadas.

## Consecuencias

- archivos, transcripciones y conversaciones no se persisten por defecto;
- preferencias requieren confirmacion y pueden eliminarse;
- telemetria de IA no guarda contenido;
- fallas de IA no afectan el registro textual;
- estas capacidades se habilitan solo despues de validar el MVP.
