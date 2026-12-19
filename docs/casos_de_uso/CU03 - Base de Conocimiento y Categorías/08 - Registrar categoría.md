# 08 · Registrar categoría

| Campo | Valor |
|---|---|
| Caso de uso | CU03 · Base de Conocimiento y Categorías |
| Comando | `REGISTRAR_CATEGORIA[nombre, descripcion]` |
| Acceso | Director |
| Actores | Director |

> Diagrama de secuencia: [REGISTRAR_CATEGORIA](<../../diagramas_secuencia/CU03 - Base de Conocimiento y Categorías/REGISTRAR_CATEGORIA.md>)

## Precondiciones

- El remitente está registrado con rol `DIRECTOR`.

## Pasos

1. El Director envía el comando con los datos.
2. El sistema verifica que el remitente sea Director.
3. Valida los campos.
4. Crea una categoría activa.
5. Responde con la categoría creada.

## Validaciones

| Campo | Regla | Mensaje |
|---|---|---|
| `nombre` | Obligatorio, texto de 3 a 50 caracteres | El campo 'nombre' debe tener entre 3 y 50 caracteres. |
| `descripcion` | Opcional, texto de 5 a 500 caracteres | El campo 'descripcion' debe tener entre 5 y 500 caracteres. |

## Respuesta

Título **Categoria Registrada**. Una fila con las columnas `Id`, `Nombre`, `Descripcion`, `Activo`.

## Errores

| Caso | Mensaje |
|---|---|
| Remitente sin el rol requerido | No tienes permiso para ejecutar este comando. |
| Campo faltante o con tipo o longitud incorrectos | Mensajes de *Validaciones* |

## Criterios de aceptación

- [ ] Se crea una categoría activa.
- [ ] Solo el Director puede ejecutarlo.
- [ ] Se permiten duplicados: no hay validación de unicidad.
