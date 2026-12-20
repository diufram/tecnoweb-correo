# 03 · Crear usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `INSERT_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", categoria_ids=[1,2], prioridad_codigos=["ALTA"]]` |
| Acceso | Director |
| Actores | Director |

## Parámetros

| Parámetro | Tipo | Obligatorio | Regla | Mensaje |
|---|---|---|---|---|
| `ci` | string | Sí | De 5 a 20 caracteres; único. Puede llevar complemento, por ejemplo `"1234567-1B"` | El campo 'ci' debe tener entre 5 y 20 caracteres. |
| `nombre` | string | Sí | De 2 a 100 caracteres, solo letras | El campo 'nombre' debe tener entre 2 y 100 caracteres. |
| `apellido` | string | No | De 2 a 100 caracteres, solo letras. La columna admite nulo | El campo 'apellido' debe tener entre 2 y 100 caracteres. |
| `correo` | string | Sí | Correo válido de 5 a 150 caracteres; único | El campo 'correo' debe ser un correo válido. |
| `rol_codigo` | string | Sí | Código de un rol asignable: `DIR`, `TEC`, `DOC`, `EST`; es la llave de `rol`. `VIS` no se admite: el visitante no es un usuario | El campo 'rol_codigo' debe ser uno de: DIR, TEC, DOC, EST. |
| `categoria_ids` | lista de int | No | Solo para `TECNICO` o `DIRECTOR`; cada categoría debe existir y estar activa | Ver *Errores* |
| `prioridad_codigos` | lista de string | No | Solo para `TECNICO` o `DIRECTOR`; cada prioridad debe existir y estar activa | Ver *Errores* |

## Precondiciones

- El remitente es un usuario activo con rol `DIRECTOR`.

## Pasos

1. El Director envía el correo con el comando en el asunto.
2. El sistema verifica el remitente y valida los parámetros.
3. Comprueba que el `ci` y el `correo` no estén registrados.
4. Si se envían listas, comprueba que el rol sea `TECNICO` o `DIRECTOR` y que cada categoría y prioridad exista y esté activa.
5. En una sola transacción crea el usuario, activo, y las filas de `usuario_categoria` y `usuario_prioridad` con `asignado_en` igual a ahora.
6. Responde con el usuario creado.

## Reglas de negocio

- La sesión se deriva del rol: si es interno (`DIR`, `TEC`), `sesion = TRUE` y la contraseña se guarda como cadena vacía; si es externo, `sesion = FALSE` y la contraseña queda en `NULL`. Ninguna contraseña viaja por correo.
- Un técnico sin categorías o sin prioridades no es candidato en la asignación automática.

## Respuesta

Título **Usuario Creado**. Ficha con `CI`, `Nombre`, `Apellido` (vacío si no se envió), `Correo`, `Rol`, `Activo`, y las categorías y prioridades asignadas. Nunca incluye la contraseña.

## Errores

| Código | Caso | Mensaje |
|---|---|---|
| E03 | Falta un parámetro obligatorio | El campo '<campo>' es obligatorio. |
| E04 | Tipo, longitud o formato incorrectos | Mensajes de *Parámetros*; los errores de varios campos salen juntos |
| E05 | Parámetro que el comando no define | El parámetro '<clave>' no existe en el comando INSERT_USUARIO. Parámetros disponibles: … |
| E06 | Remitente sin permiso | No tienes permiso para ejecutar este comando. |
| E08 | `ci` ya registrado | El CI '<ci>' ya está registrado. |
| E08 | `correo` ya registrado | El correo '<correo>' ya está registrado. |
| E08 | Listas para un rol que no es `TECNICO` ni `DIRECTOR` | Solo un técnico o un director (TEC, DIR) puede tener categorías y prioridades. |
| E08 | Categorías o prioridades inexistentes o inactivas | No existen o están inactivas: categorías <ids>, prioridades <códigos>. No se guardó nada. |

## Criterios de aceptación

- [ ] Crea el usuario activo con el rol indicado.
- [ ] Los internos quedan con `sesion = TRUE` y los externos con `sesion = FALSE`.
- [ ] Las listas crean sus filas de asociación con la fecha de asignación.
- [ ] Un duplicado de CI o de correo se rechaza sin crear nada.
- [ ] Si una categoría o prioridad no es válida, no se guarda ni el usuario.
- [ ] La contraseña nunca se devuelve.

## Ejemplos

```text
INSERT_USUARIO[ci="8812345", nombre="Ana", apellido="Pérez", correo="ana@uagrm.edu.bo", rol_codigo="TEC", categoria_ids=[1,2,5], prioridad_codigos=["ALTA","MEDIA"]]
INSERT_USUARIO[ci="7654321", nombre="Luis", apellido="Rojas", correo="luis@uagrm.edu.bo", rol_codigo="EST"]
```
