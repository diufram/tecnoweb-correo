# Especificación Técnica de Indicadores de Rendimiento (KPIs): FRT y MTTR

Este documento describe la fundamentación teórica, la formulación matemática, el modelo de captura de marcas de tiempo (*timestamps*) y la lógica de procesamiento implementada en el módulo `modules.reportes` (**CU7**) del **Sistema de Mesa de Ayuda DEDETE** para el cálculo de los indicadores **FRT** (*First Response Time*) y **MTTR** (*Mean Time to Resolution*).

---

## 1. Marco Conceptual (Estándar ITIL / GQM)

Bajo las buenas prácticas de gestión de servicios de TI (**ITIL v4**) y el enfoque **GQM** (*Goal-Question-Metric*), los indicadores de tiempo permiten evaluar de forma objetiva la eficiencia operativa del soporte de Nivel 2 (atención humana mediante tickets escalados desde el widget de Moodle o sincronizados por correo electrónico).

* **FRT (Tiempo de Primera Respuesta):** Mide la agilidad del equipo técnico para acusar recibo y emitir la primera intervención humana relevante sobre un incidente escalado.
* **MTTR (Tiempo Medio de Resolución):** Mide la eficiencia integral del proceso de soporte desde la creación del ticket hasta la solución definitiva del problema reportado por el Solicitante.

---

## 2. Formulación Matemática

### 2.1. Tiempo de Primera Respuesta ($FRT$)

Para un conjunto de $N$ tickets escalados que han recibido al menos una respuesta técnica en un período de evaluación determinado, el Tiempo de Primera Respuesta promedio se define como:

$$FRT = \frac{1}{N} \sum_{i=1}^{N} \left( t_{\text{primera\_respuesta}, i} - t_{\text{apertura}, i} \right)$$

Donde:
* $t_{\text{apertura}, i}$: Marca de tiempo exacta (`TIMESTAMP`) en que el ticket $i$ es persistido en estado `Abierto` (**CU4**).
* $t_{\text{primera\_respuesta}, i}$: Marca de tiempo exacta en que un **Técnico de Soporte** o el **Director** emite el primer mensaje de respuesta válido desde la bandeja de incidentes (**CU6**), excluyendo las respuestas automáticas generadas por el bot (**CU3**) o las notificaciones de confirmación de apertura (**CU5**).
* $N$: Total de tickets atendidos en el intervalo consultado.

---

### 2.2. Tiempo Medio de Resolución ($MTTR$)

Para un conjunto de $M$ tickets cerrados o resueltos satisfactoriamente en un período determinado, el Tiempo Medio de Resolución se calcula mediante:

$$MTTR = \frac{1}{M} \sum_{j=1}^{M} \left( t_{\text{resolucion}, j} - t_{\text{apertura}, j} \right)$$

Donde:
* $t_{\text{apertura}, j}$: Marca de tiempo de creación del ticket $j$ (**CU4**).
* $t_{\text{resolucion}, j}$: Marca de tiempo en que el ticket $j$ transiciona al estado `Resuelto` o `Cerrado` dentro de la bandeja de gestión (**CU6**).
* $M$: Total de tickets resueltos en el intervalo consultado ($M > 0$).

---

## 3. Ciclo de Vida del Ticket y Captura de Marcas de Tiempo

El sistema registra automáticamente las marcas de tiempo en la base de datos (**PostgreSQL**) durante las transiciones de estado del incidente para garantizar la integridad de las métricas y evitar manipulación manual:

```mermaid
stateDiagram-v2
    [*] --> Abierto: CU4 - Apertura Ticket\n[Registra t_apertura]
    
    Abierto --> EnProceso: CU6 - Primera Respuesta Técnica\n[Registra t_primera_respuesta]
    
    EnProceso --> EsperandoRespuesta: CU5 / CU6 - Solicitud de datos al usuario
    EsperandoRespuesta --> EnProceso: CU5 - Parser sincroniza correo entrante
    
    EnProceso --> Resuelto: CU6 - Solución aplicada\n[Registra t_resolucion]
    
    Resuelto --> Cerrado: Confirmación / Cierre administrativo
    Cerrado --> [*]
```

### Reglas de Negocio para el Registro de Timestamps

1. **Inmutabilidad de $t_{\text{apertura}}$:** Se asigna mediante `CURRENT_TIMESTAMP` en el servidor de base de datos al momento en que el módulo `modules.soporte` crea el registro del ticket tras el escalamiento desde Moodle.
2. **Disparo Único de $t_{\text{primera\_respuesta}}$:** El campo `first_response_at` permanece en estado `NULL` mientras el ticket esté en `Abierto`. En el instante en que un actor con rol `TECNICO` o `DIRECTOR` envía el primer mensaje en el hilo (**CU6**), el servicio verifica `if (ticket.getFirstResponseAt() == null)` y persiste la marca de tiempo. Las respuestas posteriores en el mismo hilo no sobrescriben este valor.
3. **Actualización de $t_{\text{resolucion}}$:** Se registra en el campo `resolved_at` cuando el estado cambia a `Resuelto`. Si un ticket es reabierto por el Solicitante mediante una respuesta de correo (*parseada* en **CU5**), el campo `resolved_at` se invalida (`NULL`) y vuelve a calcularse cuando el incidente alcanza su resolución definitiva.

---

## 4. Implementación en la Arquitectura del Sistema

El cálculo de los indicadores se ejecuta dentro del paquete `modules.reportes` siguiendo el flujo de capas:

| Componente | Responsabilidad en el Cálculo |
| :--- | :--- |
| **`IndicadoresController`** | Recibe los filtros de consulta del Director (rango de fechas `fechaInicio` – `fechaFin`, categoría de incidente, rol del solicitante o ID de técnico específico). |
| **`IndicadoresService`** | Valida el rango temporal, invoca las consultas de agregación, previene divisiones por cero ($N = 0$ o $M = 0$) y formatea los resultados (minutos, horas o días) en un `ResponseDTO`. |
| **`TicketRepository`** | Ejecuta consultas optimizadas en JPQL / SQL nativo utilizando `EXTRACT(EPOCH FROM ...)` en PostgreSQL para obtener las diferencias exactas en segundos antes de promediar. |

### Ejemplo de Consulta de Agregación (PostgreSQL / JPQL)

```sql
SELECT 
    COUNT(t.id) AS total_tickets,
    AVG(EXTRACT(EPOCH FROM (t.first_response_at - t.created_at)) / 60.0) AS frt_minutos,
    AVG(EXTRACT(EPOCH FROM (t.resolved_at - t.created_at)) / 3600.0) AS mttr_horas
FROM tickets t
WHERE t.deleted_at IS NULL
  AND t.created_at BETWEEN :fechaInicio AND :fechaFin
  AND t.resolved_at IS NOT NULL;
```

---

## 5. Interpretación Operativa para la DEDETE

* **FRT Bajo ($\le 30\text{ min}$):** Indica alta disponibilidad del equipo técnico y eficacia en las alertas asíncronas enviadas por correo electrónico (**CU5**).
* **FRT Alto:** Evidencia cuellos de botella en la asignación de tickets por especialidad o saturación de la bandeja de entrada.
* **MTTR Bajo:** Refleja que la consolidación previa de datos de Moodle (**CU4**) y el historial conversacional del bot (**CU3**) proporcionan al técnico el contexto suficiente para diagnosticar y resolver el problema sin repreguntar al usuario.
* **MTTR Alto:** Sugiere incidencias complejas recurrentes que deben ser documentadas y agregadas como nuevas entradas en la **Base de Conocimiento** (**CU3**) para que el bot las resuelva de forma autónoma en el futuro.