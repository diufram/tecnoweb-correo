# 02 · Ver usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `VIEW_USUARIO[ci="8812345"]` |
| Acceso | Director; el Técnico solo sus propios datos |
| Actores | Director, Técnico |

## Parámetros

| Parámetro | Tipo | Obligatorio | Regla | Mensaje |
|---|---|---|---|---|
| `ci` | string | Sí | De 5 a 20 caracteres | El campo 'ci' debe tener entre 5 y 20 caracteres. |

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR` o `TECNICO`.

## Pasos

1. El remitente envía el correo con el comando en el asunto.
2. El sistema verifica el remitente y valida el parámetro.
3. Si el remitente es Técnico, comprueba que el `ci` sea el suyo.
4. Busca el usuario con sus categorías y prioridades.
5. Responde con la ficha del usuario.

## Respuesta

Título **Usuario**. Ficha con `CI`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`, y las listas de `Categorías` y `Prioridades` que atiende, cada una con la fecha en que se le asignó (`asignado_en`). Nunca incluye la contraseña.

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E03 | Falta el `ci` | El campo 'ci' es obligatorio. |
| E04 | `ci` con tipo o longitud incorrectos | Mensaje de *Parámetros* |
| E05 | Parámetro que el comando no define | El parámetro '<clave>' no existe en el comando VIEW_USUARIO. Parámetros disponibles: ci. |
| E06 | Remitente sin permiso, o Técnico que consulta a otro usuario | No tienes permiso para ejecutar este comando. / Solo puedes consultar tus propios datos. |
| E07 | El `ci` no existe | No existe un usuario con CI <ci>. |

## Criterios de aceptación

- [ ] El Director consulta a cualquier usuario.
- [ ] El Técnico solo se consulta a sí mismo.
- [ ] La ficha incluye categorías y prioridades con su fecha de asignación.
- [ ] La contraseña nunca se devuelve.

## Ejemplos

```text
VIEW_USUARIO[ci="8812345"]
```
