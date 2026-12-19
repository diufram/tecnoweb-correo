# 05 · Desactivar FAQ

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `DESACTIVAR_FAQ[faq_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [DESACTIVAR_FAQ](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/DESACTIVAR_FAQ.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el id.
2. El sistema verifica que el remitente sea Director.
3. Valida el campo.
4. Busca la FAQ.
5. Marca `activo = false` (borrado lógico).
6. Responde con la FAQ desactivada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `faq_id` | Obligatorio, número entero mayor que 0 | El campo 'faq_id' debe ser un número entero. |

## Respuesta

Título **Faq Desactivada**. Una fila con las columnas `Id`, `Pregunta`, `Respuesta`, `Activo` (`Activo` en `no`).

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe una FAQ con ese `faq_id` | No se encontró la FAQ con id <faq_id>. |

## Criterios de aceptación

- [ ] La FAQ queda con `activo = false` y su fila se conserva.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Un id inexistente devuelve error.
