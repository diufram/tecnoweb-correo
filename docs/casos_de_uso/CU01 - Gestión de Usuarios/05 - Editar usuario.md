# 05 · Editar usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `ACTUALIZAR_USUARIO[usuario_id, nombre, apellido, correo, contrasenia, activo]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [ACTUALIZAR_USUARIO](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/ACTUALIZAR_USUARIO.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.
- Los campos después de `usuario_id` son opcionales: un valor vacío (`[3, , "Paz"]`) significa «no cambiar».

## Pasos

1. El Director envía el comando con el id y los campos a cambiar.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos enviados.
4. Comprueba que haya al menos un campo para cambiar.
5. Busca el usuario y, si cambia el correo, que no lo use otro.
6. Actualiza solo los campos enviados.
7. Responde con el usuario actualizado.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `usuario_id` | Obligatorio, número entero mayor que 0 | El campo 'usuario_id' debe ser un número entero. |
| `nombre` | Opcional, texto de 2 a 50 caracteres | El campo 'nombre' debe tener entre 2 y 50 caracteres. |
| `apellido` | Opcional, texto de 2 a 50 caracteres | El campo 'apellido' debe tener entre 2 y 50 caracteres. |
| `correo` | Opcional, formato válido, de 5 a 100 caracteres, único | El campo 'correo' debe ser un correo válido. |
| `contrasenia` | Opcional, texto de 6 a 50 caracteres | El campo 'contrasenia' debe tener entre 6 y 50 caracteres. |
| `activo` | Opcional, `true` o `false` sin comillas | El campo 'activo' debe ser true o false. |

## Respuesta

Título **Usuario Actualizado**. Una fila con las columnas `Id`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`. El rol no se cambia por comando. Nunca incluye la contraseña.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No se envía ningún campo para cambiar | Indica al menos un campo para actualizar. |
| El `usuario_id` no existe | No se encontró el usuario con id <usuario_id>. |
| El correo ya está registrado | El correo '<correo>' ya está registrado. |

## Criterios de aceptación

- [ ] Cambia solo los campos enviados.
- [ ] Se rechaza un correo usado por otro usuario.
- [ ] Se rechaza el comando sin campos para cambiar.
- [ ] Solo el Director puede ejecutarlo.
- [ ] La contraseña nunca se devuelve.
