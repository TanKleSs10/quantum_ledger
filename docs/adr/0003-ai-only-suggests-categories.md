# ADR-0003: La IA solo sugiere categorias

## Estado

Aceptado.

## Contexto

La confianza declarada por un modelo no es una probabilidad calibrada. Aprender una
keyword incorrecta contamina futuras clasificaciones.

## Decision

La resolucion por keyword confirmada es determinista. Si no existe match, la IA
puede sugerir categoria, keyword y confianza estructuradas. Toda sugerencia queda
pendiente, sin importar confianza.

Solo aceptar o elegir una categoria puede crear una keyword del perfil.

## Consecuencias

- la confianza ordena o explica, pero no confirma;
- la indisponibilidad de IA no bloquea un gasto valido;
- las respuestas se validan contra catalogo permitido;
- llamadas externas ocurren fuera de transacciones;
- pruebas usan proveedores simulados.
