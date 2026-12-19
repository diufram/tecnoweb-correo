# 06 · Listar categorías

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `LISTAR_CATEGORIA[*]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [LISTAR_CATEGORIA](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/LISTAR_CATEGORIA.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía `LISTAR_CATEGORIA[*]` o `LISTAR_CATEGORIA[activo]`.
2. El sistema verifica que el remitente sea Director.
3. Valida el filtro, si se envió.
4. Consulta las categorías (todas, o solo las activas o inactivas).
5. Responde con la tabla.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `activo` | Opcional, `true` o `false` sin comillas | El campo 'activo' debe ser true o false. |

## Respuesta

Título **Categorias**. Una fila por categoría con las columnas `Id`, `Nombre`, `Descripcion`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |

## Criterios de aceptación

- [ ] Con `[*]` lista todas, activas e inactivas.
- [ ] Con `[true]` o `[false]` filtra por `activo`.
- [ ] Solo el Director puede ejecutarlo.
