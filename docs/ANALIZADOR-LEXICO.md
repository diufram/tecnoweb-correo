# Analizador Léxico y Flujo de Comandos por Correo

Este documento explica de principio a fin cómo funciona el analizador léxico del proyecto, **de dónde obtiene cada dato** y cómo valida los tipos antes de ejecutar operaciones en PostgreSQL.

---

## 1. Flujo General de un Correo Entrante

```text
Correo POP3 (mail.tecnoweb.org.bo:110)
   │
   ▼
Pop3MailListener (shared/infra/email/Pop3MailListener.java)
   ├─ Extrae remitente: message.getFrom() -> senderEmail
   └─ Extrae SOLO el Asunto (Subject) decodificado en UTF-8
   │
   ▼
LexicalAnalyzer (shared/core/command/LexicalAnalyzer.java)
   ├─ 1. Autorización en PostgreSQL (User.email y User.active = true)
   ├─ 2. Tokenización con Lexer.parse(rawSubject) -> CommandDTO
   ├─ 3. Validación de esquema y tipos (validateSchemaTypes)
   └─ 4. Enrutamiento directo al Service (CategoryService / PriorityService)
   │
   ▼
SMTPService (shared/infra/email/SMTPService.java)
   └─ Responde al remitente en HTML ("Mesa de ayuda")
```

---

## 2. ¿De dónde obtiene los datos?

1. **Remitente (`senderEmail`):**
   - Lo obtiene [Pop3MailListener.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/infra/email/Pop3MailListener.java) desde la cabecera `From` del mensaje POP3 (`InternetAddress.getAddress()`).
   - Se compara contra la tabla `usuario` mediante JPQL en [LexicalAnalyzer.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/command/LexicalAnalyzer.java):
     ```sql
     SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email) AND u.active = true
     ```
2. **Comando y parámetros (`rawSubject`):**
   - Se leen **exclusivamente del `Subject` (Asunto)** del correo; el cuerpo del mensaje se ignora.
   - `Pop3MailListener.decodeSubjectText(...)` despliega saltos de línea de cabeceras RFC (`MimeUtility.unfold`), decodifica palabras MIME RFC-2047 (`=?UTF-8?B?...?=` / `=?UTF-8?Q?...?=`) con `MimeUtility.decodeText` y recupera bytes UTF-8 si un cliente los envió sin cabecera MIME.

---

## 3. Cómo funciona `Lexer` (Máquina de Estados)

[Lexer.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/command/Lexer.java) recorre el `Subject` carácter por carácter (sin depender de `split(",")` ni expresiones regulares frágiles) y construye un [CommandDTO.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/dto/CommandDTO.java):

1. **Nombre del comando:** lee `[A-Za-z][A-Za-z0-9_]*` y lo normaliza a mayúsculas (ej. `INSERT_PRIORIDAD`).
2. **Corchete de apertura `[`:** si inmediatamente sigue `]`, retorna parámetros vacíos (`HELP[]`, `LIST_CATEGORIA[]`).
3. **Lista de parámetros `clave=valor`:**
   - Lee la clave (`[A-Za-z_][A-Za-z0-9_]*`) en minúsculas y verifica que no esté repetida.
   - Consume `=` (tolerando espacios adicionales alrededor).
   - Detecta automáticamente el tipo léxico ([ParamType.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/dto/ParamType.java)) según el inicio del valor:

| Tipo (`ParamType`) | Cómo se escribe en el `Subject` | Reglas soportadas |
| :--- | :--- | :--- |
| `STRING` | `nombre="Subir examenes"` | Comillas dobles `"..."`, UTF-8 completo, comas internas y escapes `\"`, `\\`, `\n`, `\r`, `\t`. |
| `INTEGER` | `id=1`, `peso=1`, `horas=20` | Entero sin comillas (`-?[0-9]+`). Rechaza decimales (`1.5`) o letras pegadas (`12a`). |
| `BOOLEAN` | `activo=true`, `sesion=false` | Palabra exacta `true` o `false` sin comillas. |
| `INT_ARRAY` | `prioridad=[1,2,3,4]` | Corchetes `[...]` con enteros homogéneos sin comillas. |
| `STRING_ARRAY` | `tags=["Red", "VPN"]` | Corchetes `[...]` con cadenas homogéneas entre comillas `"..."`. |
| `EMPTY_ARRAY` | `prioridad=[]` | Corchetes vacíos compatibles tanto con listas de enteros como de strings. |

4. **Cierre `]` y `;` opcional:** valida que no queden comas colgantes (`[a=1,]`) ni texto basura después de `]`. Si hay error de sintaxis, lanza `LexerException` con la posición exacta del fallo.

---

## 4. Almacenamiento en `CommandDTO` y Validación de Esquema

- Cada parámetro queda guardado en un `Map<String, CommandParamValue>` (`LinkedHashMap`), donde [CommandParamValue.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/dto/CommandParamValue.java) conserva:
  - `type` (`ParamType`)
  - `rawValue` (para escalares)
  - `listValues` (para arreglos)
- Gracias a que los parámetros son **nombrados (`clave=valor`)**, pueden enviarse **en cualquier orden** y omitir parámetros opcionales (por ejemplo `descripcion` o `activo`).
- [CommandInputValidator.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/validation/CommandInputValidator.java) y [LexicalAnalyzer.java](file:///d:/universidad/Tecno%20WEb/Correo%202026-2/tecnoweb-correo/src/main/java/com/tecnoweb/correo/shared/core/command/LexicalAnalyzer.java) validan:
  1. Que no existan claves desconocidas para ese comando (`rejectUnknownKeys`).
  2. Que existan las claves obligatorias (`requireString`, `requirePositiveInt`, `requirePositiveLong`).
  3. Que el `ParamType` coincida (por ejemplo rechazar `peso="1"` o `nombre=123`).
  4. Longitudes máximas de PostgreSQL (`nombre <= 100` en `categoria`, `nombre <= 50` y `codigo <= 20` en `prioridad`) y enteros positivos (`> 0`).
- Si falta un campo o el tipo es incorrecto, se devuelve un mensaje con la firma exacta esperada, por ejemplo:
  `INSERT_PRIORIDAD[nombre: string, codigo: string, peso: int, horas: int]`

---

## 5. Cómo agregar un comando nuevo con arreglos (ejemplo `INSERT_USUARIO`)

Cuando implementes un módulo nuevo (como usuarios con prioridades `INSERT_USUARIO[nombre="Juan", correo="juan@uagrm.edu.bo", sesion=false, prioridad=[1,2,3,4]]`), el `Lexer` **ya lo parsea automáticamente** sin modificar `Lexer.java`. Solo debes:
1. Registrar el comando en `commandHandlers` y `validateSchemaTypes` dentro de `LexicalAnalyzer.java`.
2. Leer la lista en tu servicio usando:
   ```java
   List<Long> priorityIds = CommandInputValidator.optionalPositiveLongList(
           command, "prioridad", INSERT_SIGNATURE
   );
   ```
3. Buscar cada `Priority` por ID y agregarla a `user.getPriorities().add(priority)` antes de persistir el `User` para reflejarlo en la tabla intermedia `usuario_prioridad`.

