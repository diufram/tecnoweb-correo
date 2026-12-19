# 10 · Desactivar categoría

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `DESACTIVAR_CATEGORIA[categoria_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [DESACTIVAR_CATEGORIA](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/DESACTIVAR_CATEGORIA.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el id.
2. El sistema verifica que el remitente sea Director.
3. Valida el campo.
4. Busca la categoría.
5. Marca `activo = false` (borrado lógico).
6. Responde con la categoría desactivada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `categoria_id` | Obligatorio, número entero mayor que 0 | El campo 'categoria_id' debe ser un número entero. |

## Respuesta

Título **Categoria Desactivada**. Una fila con las columnas `Id`, `Nombre`, `Descripcion`, `Activo` (`Activo` en `no`).

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe una categoría con ese `categoria_id` | No se encontró la categoría con id <categoria_id>. |

## Criterios de aceptación

- [ ] La categoría queda con `activo = false` y su fila se conserva.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Un id inexistente devuelve error.
