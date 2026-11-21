# Comandos globales

Comandos que no pertenecen a un caso de uso en particular: están disponibles para todo el sistema.

| Comando | Acceso | Descripción |
|---|---|---|
| `AYUDA[]` | Público | Devuelve el manual con los comandos del sistema |

## AYUDA

- **Acceso:** público. Lo puede ejecutar cualquier remitente, aunque no esté registrado, sin pasar por la verificación de usuario.
- **Qué hace:** es donde se registran y documentan los comandos del sistema. Cada caso de uso agrega aquí sus comandos.
- **Respuesta:** un correo con el listado de comandos, su sintaxis y un ejemplo de cada uno.

### Pendiente de definir

- Si el listado se filtra según quién lo pide (un remitente no registrado vería solo los comandos públicos; un Director vería todos).
- Formato exacto de la respuesta (agrupado por caso de uso o por orden alfabético).
- Cómo se mantiene el listado cuando se agrega un comando nuevo (a mano o generado desde el registro de comandos).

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

## Línea `Uso:` de los errores

Toda respuesta de error termina con la línea `Uso:` del comando, que el sistema **genera** desde los campos declarados del comando (no se escribe a mano):

- `NOMBRE[campo: tipo, ...]` cuando hay campos obligatorios.
- Un `?` después del nombre marca un campo opcional: `correo?: correo`.
- `NOMBRE[*] o NOMBRE[filtro?: tipo, ...]` cuando todos los campos son opcionales (por ejemplo, los listados).
- `NOMBRE[*]` cuando el comando no tiene campos.

Tipos que se muestran: `texto`, `entero`, `booleano`, `fecha`, `fecha_hora`, `correo`. Las líneas `Uso:` escritas en los documentos de cada caso de uso son orientativas; vale la generada.

## Respuesta de los comandos que guardan datos

Todo comando que **crea o modifica** un registro (`REGISTRAR_*`, `ACTUALIZAR_*`, `DESACTIVAR_*`) responde con **el registro ya guardado**, tal como quedó en la base de datos, y nunca con un mensaje vacío. Nunca incluye datos sensibles como la `contrasenia`.
