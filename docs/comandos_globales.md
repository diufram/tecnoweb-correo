# Comandos por correo: sintaxis global

Todo comando viaja en el **asunto** del correo. Este documento define la sintaxis común; cada caso de uso define sus comandos.

## Gramática del asunto

```
ASUNTO   := "HELP[]" | COMANDO "[" [ PARAM { "," PARAM } ] "]"
COMANDO  := VERBO "_" ENTIDAD
PARAM    := clave "=" VALOR
VALOR    := TEXTO | ENTERO | DECIMAL | BOOLEANO | FECHA | LISTA | @cuerpo
```

1. El nombre del comando va en mayúsculas (se acepta en minúsculas y se normaliza). Las claves van en minúsculas `snake_case` y llevan el nombre de la columna cuando existe.
2. Los corchetes son obligatorios aunque no haya parámetros: `LIST_CATEGORIA[]`. No existe `[*]`.
3. Los espacios alrededor de `,` y `=` se ignoran fuera de las comillas. Un `;` final se ignora.
4. Una clave repetida es un error de sintaxis; una clave que el comando no define es un error del comando. Nunca se ignoran en silencio.
5. Un parámetro opcional se omite: no se envía su clave. No existen valores vacíos ni `null`.

## Tipos

| Tipo | Formato en el asunto | Ejemplo |
|---|---|---|
| texto | Entre comillas dobles; `\"` y `\\` escapan, `\n` y `\t` también | `nombre="Error 404"` |
| entero | Dígitos con signo opcional | `id=15` |
| decimal | Con punto decimal | `sla_horas_resolucion=4.5` |
| booleano | `true` o `false`, sin comillas | `activo=false` |
| fecha | `yyyy-MM-dd` sin comillas, una fecha que exista | `desde=2026-12-01` |
| lista | Entre corchetes, de un solo tipo (enteros, decimales o textos); `[]` es una lista vacía | `categoria_ids=[1,3,4]` |

El lector reconoce el literal y cada comando lo compara con el tipo que declara: `id="15"` es un error de tipo porque `id` es entero.

## Texto largo: `@cuerpo`

El valor `@cuerpo`, sin comillas, toma el texto del cuerpo del correo. Sirve para textos de más de una frase, porque muchos clientes de correo cortan los asuntos largos.

```
INSERT_FAQ[pregunta="¿Cómo subo una tarea?", respuesta=@cuerpo]
```

Si el correo no tiene texto en el cuerpo, es un error. Antes de leer el asunto se decodifica (RFC 2047) y se unen sus líneas plegadas.

## Ayuda

`HELP[]` no tiene parámetros y responde con la tabla de todos los comandos: acceso y uso. El uso se escribe `clave:tipo` y las claves opcionales llevan `?`, por ejemplo `UPDATE_X[id:int, nombre?:string]`. Enviar parámetros a `HELP` es un error.

## Errores de formato

| Caso | Mensaje |
|---|---|
| Asunto vacío | El asunto está vacío. Se esperaba COMANDO[clave=valor, ...] o HELP[]. |
| Texto libre o sin corchetes | El asunto debe tener la forma COMANDO[clave=valor, ...]. Envía HELP[] para ver los comandos disponibles. |
| No empieza con un nombre | El asunto debe empezar con el nombre del comando, por ejemplo HELP[]. |
| Parámetro sin `=` | Después de '<clave>' se esperaba '='. Los parámetros se escriben clave=valor. |
| Parámetro sin valor | El parámetro '<clave>' no tiene valor. |
| Clave repetida | El parámetro '<clave>' está repetido. |
| Comillas o comas mal puestas | Se indica qué revisar y la posición. |
| `@cuerpo` sin texto en el correo | El parámetro '<clave>' usa @cuerpo, pero el correo no tiene texto en el cuerpo. |
| Comando inexistente | El comando '<nombre>' no existe. Envía HELP[] para ver los disponibles. |
| Parámetro no definido | El parámetro '<clave>' no existe en el comando <COMANDO>. Parámetros disponibles: … |

Los errores de campos (obligatorio, tipo, longitud, formato) se agrupan en un solo mensaje, un texto por campo. Los de permisos y de negocio los define cada caso de uso.
