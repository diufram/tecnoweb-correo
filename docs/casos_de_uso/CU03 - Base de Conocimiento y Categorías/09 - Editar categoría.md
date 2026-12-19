# 09 · Editar categoría

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `ACTUALIZAR_CATEGORIA[categoria_id, nombre, descripcion, activo]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [ACTUALIZAR_CATEGORIA](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/ACTUALIZAR_CATEGORIA.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.
- Los campos después del id son opcionales: un valor vacío (`[2, , "Texto"]`) significa «no cambiar».

## Pasos

1. El Director envía el comando con el id y los campos a cambiar.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos enviados.
4. Comprueba que haya al menos un campo para cambiar.
5. Busca la categoría y actualiza solo los campos enviados.
6. Responde con la categoría actualizada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `categoria_id` | Obligatorio, número entero mayor que 0 | El campo 'categoria_id' debe ser un número entero. |
| `nombre` | Opcional, texto de 3 a 50 caracteres | El campo 'nombre' debe tener entre 3 y 50 caracteres. |
| `descripcion` | Opcional, texto de 5 a 500 caracteres | El campo 'descripcion' debe tener entre 5 y 500 caracteres. |
| `activo` | Opcional, `true` o `false` sin comillas | El campo 'activo' debe ser true o false. |

## Respuesta

Título **Categoria Actualizada**. Una fila con las columnas `Id`, `Nombre`, `Descripcion`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No se envía ningún campo para cambiar | Indica al menos un campo para actualizar. |
| No existe una categoría con ese `categoria_id` | No se encontró la categoría con id <categoria_id>. |

## Criterios de aceptación

- [ ] Cambia solo los campos enviados.
- [ ] Se rechaza el comando sin campos para cambiar.
- [ ] Solo el Director puede ejecutarlo.
