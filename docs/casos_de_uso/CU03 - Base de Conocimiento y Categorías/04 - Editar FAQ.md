# 04 · Editar FAQ

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `ACTUALIZAR_FAQ[faq_id, pregunta, respuesta, activo]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [ACTUALIZAR_FAQ](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/ACTUALIZAR_FAQ.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.
- Los campos después del id son opcionales: un valor vacío (`[2, , "Texto"]`) significa «no cambiar».

## Pasos

1. El Director envía el comando con el id y los campos a cambiar.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos enviados.
4. Comprueba que haya al menos un campo para cambiar.
5. Busca la FAQ y actualiza solo los campos enviados.
6. Responde con la FAQ actualizada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `faq_id` | Obligatorio, número entero mayor que 0 | El campo 'faq_id' debe ser un número entero. |
| `pregunta` | Opcional, texto de 5 a 500 caracteres | El campo 'pregunta' debe tener entre 5 y 500 caracteres. |
| `respuesta` | Opcional, texto de 5 a 500 caracteres | El campo 'respuesta' debe tener entre 5 y 500 caracteres. |
| `activo` | Opcional, `true` o `false` sin comillas | El campo 'activo' debe ser true o false. |

## Respuesta

Título **Faq Actualizada**. Una fila con las columnas `Id`, `Pregunta`, `Respuesta`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No se envía ningún campo para cambiar | Indica al menos un campo para actualizar. |
| No existe una FAQ con ese `faq_id` | No se encontró la FAQ con id <faq_id>. |

## Criterios de aceptación

- [ ] Cambia solo los campos enviados.
- [ ] Se rechaza el comando sin campos para cambiar.
- [ ] Solo el Director puede ejecutarlo.
