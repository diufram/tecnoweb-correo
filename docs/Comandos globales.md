# Comandos globales

Comandos que no pertenecen a un caso de uso en particular: están disponibles para todo el sistema.

| Comando | Acceso | Descripción |
|---|---|---|
| `AYUDA[*]` | Público | Devuelve el manual con los comandos del sistema |

## Sintaxis de los comandos

Los comandos se escriben en el **Asunto** del correo: `COMANDO[valor1, valor2]`. Es solo posicional: el orden de los valores lo define cada comando.

- `[*]` o `[]` significa "sin valores" (todos, en los listados).
- Un valor vacío (`[3, , "Paz"]`) significa "no enviado" y solo se permite en campos opcionales. Los opcionales van al final del comando.
- Los nombres de los comandos van en español: `VERBO_ENTIDAD`. Los campos que referencian a otra entidad se llaman `<entidad>_id`: `ticket_id`, `usuario_id`.

## AYUDA

- **Acceso:** público. Lo puede ejecutar cualquier remitente, aunque no esté registrado.
- **Qué hace:** lista todos los comandos del sistema.
- **Respuesta:** una tabla con `Comando`, `Acceso` (`Público` o el rol que lo ejecuta) y `Uso` (la sintaxis con los tipos de cada campo).

### Pendiente de definir

- Si el listado se filtra según quién lo pide (hoy muestra todos los comandos).

## Validaciones genéricas de campos

Todos los comandos validan solo lo básico: que el campo venga y que sea del tipo correcto. Cada caso de uso lista sus campos con el mensaje exacto.

| Tipo | Cómo se escribe | Correcto | Incorrecto |
|---|---|---|---|
| **Texto** | Entre comillas dobles | `"Ana"` | `Ana` |
| **Número entero** | Sin comillas | `1232` | `"1232"`, `12.5` |
| **Booleano** | `true` o `false`, sin comillas | `true` | `"true"`, `si` |
| **Fecha** | Texto entre comillas con formato `yyyy-MM-dd` | `"2026-11-20"` | `"20/11/2026"`, `"2026-02-30"` |
| **Fecha y hora** | Texto entre comillas con formato `yyyy-MM-ddTHH:mm:ss` | `"2026-11-20T14:30:00"` | `"2026-11-20 14:30"` |
| **Correo** | Texto entre comillas con formato de correo | `"ana@correo.com"` | `"ana@"`, `ana@correo.com` |

Plantillas de mensaje (se reemplaza `<campo>` por el nombre del campo):

| Validación | Mensaje |
|---|---|
| Campo obligatorio ausente o vacío | El campo '<campo>' es obligatorio. |
| Texto sin comillas | El campo '<campo>' debe ser un texto entre comillas. |
| Número incorrecto | El campo '<campo>' debe ser un número entero. |
| Booleano incorrecto | El campo '<campo>' debe ser true o false. |
| Fecha incorrecta | El campo '<campo>' debe ser una fecha válida con formato yyyy-MM-dd. |
| Fecha y hora incorrecta | El campo '<campo>' debe ser una fecha y hora válidas con formato yyyy-MM-ddTHH:mm:ss. |
| Correo incorrecto | El campo '<campo>' debe ser un correo válido. |

Una fecha debe existir en el calendario: `"2026-02-30"` es inválida aunque tenga el formato correcto.

Las reglas de negocio (límites, existencia de registros, permisos) no son validaciones de campo y se definen en cada caso de uso.

## Respuestas de error

Toda respuesta de error tiene el título **Error** y el mensaje. No incluye línea `Uso:`: la sintaxis de cada comando se consulta con `AYUDA[*]`.

Los errores posibles son cuatro: formato del asunto o comando inexistente, falta de permiso, validación de campos y regla de negocio del caso de uso.

## Respuesta de los comandos que guardan datos

Todo comando que **crea o modifica** un registro (`REGISTRAR_*`, `ACTUALIZAR_*`, `DESACTIVAR_*`) responde con **el registro ya guardado**, tal como quedó en la base de datos, y nunca con un mensaje vacío. Nunca incluye datos sensibles como la `contrasenia`.
