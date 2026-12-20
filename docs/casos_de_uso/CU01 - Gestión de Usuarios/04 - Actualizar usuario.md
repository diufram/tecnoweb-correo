# 04 · Actualizar usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `UPDATE_USUARIO[ci="8812345", apellido="Pérez Rojas", activo=true]` |
| Acceso | Director |
| Actores | Director |

## Parámetros

| Parámetro | Tipo | Obligatorio | Regla | Mensaje |
|---|---|---|---|---|
| `ci` | string | Sí | De 5 a 20 caracteres; identifica al usuario y **no se puede cambiar** | El campo 'ci' debe tener entre 5 y 20 caracteres. |
| `nombre` | string | No | De 2 a 100 caracteres, solo letras | El campo 'nombre' debe tener entre 2 y 100 caracteres. |
| `apellido` | string | No | De 2 a 100 caracteres, solo letras | El campo 'apellido' debe tener entre 2 y 100 caracteres. |
| `correo` | string | No | Correo válido de 5 a 150 caracteres; único | El campo 'correo' debe ser un correo válido. |
| `rol_codigo` | string | No | Código de un rol asignable: `DIR`, `TEC`, `DOC`, `EST` | El campo 'rol_codigo' debe ser uno de: DIR, TEC, DOC, EST. |
| `activo` | boolean | No | `true` o `false` | El campo 'activo' debe ser true o false. |
| `reiniciar_contrasenia` | boolean | No | `true` vuelve la contraseña a cadena vacía | El campo 'reiniciar_contrasenia' debe ser true o false. |
| `categoria_ids` | lista de int | No | Reemplaza el conjunto completo; solo `TECNICO` o `DIRECTOR` | Ver *Errores* |
| `prioridad_codigos` | lista de string | No | Reemplaza el conjunto completo; solo `TECNICO` o `DIRECTOR` | Ver *Errores* |

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el asunto.
2. El sistema verifica el remitente y valida los parámetros.
3. Comprueba que se envíe al menos un parámetro además del `ci`.
4. Busca el usuario; si cambia el correo, comprueba que no lo use otro.
5. Aplica las reglas de rol, de activación y de listas (abajo).
6. En una sola transacción actualiza solo los campos enviados.
7. Responde con el usuario actualizado.

## Reglas de negocio

- `activo=true` reactiva al usuario; `activo=false` lo desactiva (igual que `DELETE_USUARIO`).
- Si el rol pasa a uno interno, `sesion = TRUE` y la contraseña queda en cadena vacía; si pasa a uno externo, `sesion = FALSE` y la contraseña en `NULL`.
- En las listas, los elementos nuevos se insertan con `asignado_en` igual a ahora, los que ya estaban conservan su `asignado_en` y los que faltan se quitan. `[]` quita todos; no enviar el parámetro no cambia nada.
- Un director no puede quitarse a sí mismo el rol ni desactivarse, ni dejar el sistema sin ningún director activo.

## Respuesta

Título **Usuario Actualizado**. Ficha con los datos resultantes. Nunca incluye la contraseña.

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E03 | Falta el `ci` o no se envía ningún campo para cambiar | El campo 'ci' es obligatorio. / Indica al menos un campo para actualizar. |
| E04 | Tipo, longitud o formato incorrectos | Mensajes de *Parámetros* |
| E05 | Parámetro que el comando no define | El parámetro '<clave>' no existe en el comando UPDATE_USUARIO. Parámetros disponibles: … |
| E06 | Remitente sin permiso | No tienes permiso para ejecutar este comando. |
| E07 | El `ci` no existe | No existe un usuario con CI <ci>. |
| E08 | Correo usado por otro usuario | El correo '<correo>' ya está registrado. |
| E08 | Listas para un rol que no es `TECNICO` ni `DIRECTOR` | Solo un técnico o un director puede tener categorías y prioridades. |
| E08 | Categorías o prioridades inexistentes o inactivas | No existen o están inactivas: categorías <ids>, prioridades <códigos>. No se guardó nada. |
| E08 | Dejaría al sistema sin director activo | El sistema debe conservar al menos un director activo. |

## Criterios de aceptación

- [ ] Cambia solo los campos enviados.
- [ ] El `ci` no se modifica.
- [ ] Se rechaza un correo usado por otro usuario.
- [ ] Cambiar el rol ajusta la sesión y la contraseña.
- [ ] La lista de categorías o prioridades reemplaza el conjunto y conserva las fechas de las que siguen.
- [ ] No se puede dejar al sistema sin director activo.
- [ ] Solo el Director puede ejecutarlo.

## Ejemplos

```text
UPDATE_USUARIO[ci="8812345", categoria_ids=[1,2,3]]
UPDATE_USUARIO[ci="8812345", activo=true]
UPDATE_USUARIO[ci="8812345", apellido="Pérez Rojas", reiniciar_contrasenia=true]
```
