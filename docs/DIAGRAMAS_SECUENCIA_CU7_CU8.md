# Diagramas de secuencia: CU7 y CU8

Imágenes SVG en `docs/img/`.
Capas: Analyzer (router) → Service → Repository → Modelo `Ticket` (Hibernate) → PostgreSQL.

## CU7. Gestión de Indicadores y Métricas de Rendimiento (FRT, MTTR)

Comandos: `METRICAS_FRT`, `METRICAS_MTTR`.

![Diagrama de secuencia CU7](img/cu7_secuencia.svg)

## CU8. Reportes y Estadísticas

Comando: `REPORTE_TICKETS`.

![Diagrama de secuencia CU8](img/cu8_secuencia.svg)

Nota: ambos casos son de solo lectura (`SELECT`), no abren transacción de escritura.
