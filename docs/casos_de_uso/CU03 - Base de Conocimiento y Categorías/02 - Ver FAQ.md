# 02 · Ver FAQ

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `MOSTRAR_FAQ[faq_id]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [MOSTRAR_FAQ](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/MOSTRAR_FAQ.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con el id.
2. El sistema verifica que el remitente sea Director.
3. Valida el campo.
4. Busca la FAQ.
5. Responde con su detalle.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `faq_id` | Obligatorio, número entero mayor que 0 | El campo 'faq_id' debe ser un número entero. |

## Respuesta

Título **Faq <faq_id>**. Una fila con las columnas `Id`, `Pregunta`, `Respuesta`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |
| No existe una FAQ con ese `faq_id` | No se encontró la FAQ con id <faq_id>. |

## Criterios de aceptación

- [ ] Muestra la FAQ pedida.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Un id inexistente devuelve error.
