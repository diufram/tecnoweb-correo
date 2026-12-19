# 07 · Listar roles

| Campo | Valor |
|---|---|
| Caso de uso | CU01 · Gestión de Usuarios |
| Comando | `LISTAR_ROL[*]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [LISTAR_ROL](<../../diagramas_secuencia/CU01 - Gestión de Usuarios/LISTAR_ROL.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía `LISTAR_ROL[*]`.
2. El sistema verifica que el remitente sea Director.
3. Consulta los roles.
4. Responde con la tabla.

## Validaciones

No tiene campos: solo acepta `[*]`.

## Respuesta

Título **Roles**. Una fila por rol con las columnas `Id`, `Rol`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Se envían valores en el comando | Se esperaban como máximo 0 valores y llegaron <n>. |

## Criterios de aceptación

- [ ] Lista los cuatro roles con su id.
- [ ] Solo el Director puede ejecutarlo.
