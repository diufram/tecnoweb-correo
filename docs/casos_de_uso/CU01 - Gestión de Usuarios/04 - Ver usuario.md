# 04 · Ver usuario

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `MOSTRAR_USUARIO[usuario_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [MOSTRAR_USUARIO](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/MOSTRAR_USUARIO.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el id del usuario.
2. El sistema verifica que el remitente sea Director.
3. Valida el campo.
4. Busca el usuario.
5. Responde con su detalle.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `usuario_id` | Obligatorio, número entero mayor que 0 | El campo 'usuario_id' debe ser un número entero. |

## Respuesta

Título **Usuario <usuario_id>**. Una fila con las columnas `Id`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`. Nunca incluye la contraseña.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo incorrecto | Mensajes de *Validaciones* |
| El `usuario_id` no existe | No se encontró el usuario con id <usuario_id>. |

## Criterios de aceptación

- [ ] Muestra el usuario pedido.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Un id inexistente devuelve error.
- [ ] La contraseña nunca se devuelve.
