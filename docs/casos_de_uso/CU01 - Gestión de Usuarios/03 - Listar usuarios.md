# 03 · Listar usuarios

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `LISTAR_USUARIO[*]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [LISTAR_USUARIO](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/LISTAR_USUARIO.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía `LISTAR_USUARIO[*]`.
2. El sistema verifica que el remitente sea Director.
3. Consulta todos los usuarios.
4. Responde con la tabla.

## Validaciones

No tiene campos: solo acepta `[*]`.

## Respuesta

Título **Usuarios**. Una fila por usuario con las columnas `Id`, `Nombre`, `Apellido`, `Correo`, `Rol`, `Activo`. Nunca incluye la contraseña.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Se envían valores en el comando | Se esperaban como máximo 0 valores y llegaron <n>. |

## Criterios de aceptación

- [ ] Lista a todos los usuarios, activos e inactivos.
- [ ] Solo el Director puede ejecutarlo.
- [ ] La contraseña nunca se devuelve.
