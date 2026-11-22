```mermaid
sequenceDiagram
    autonumber
    actor U as Director
    participant L as Pop3MailListener
    participant A as AnalizadorLexico
    participant V as UsuarioServicio
    participant Q as UsuarioRepositorio
    participant S as FaqServicio
    participant P as FaqRepositorio
    participant D as PostgreSQL
    participant E as SmtpServicio
    participant C as ClienteSmtp

    U->>L: DESACTIVAR_FAQ[faq_id]
    L->>A: analizar(correo)
    A->>A: leerComando(asunto)
    A->>V: verificarAcceso(remitente, roles)
    V->>Q: tieneRol(correo, roles)
    Q->>D: SELECT usuario
    D-->>Q: consulta realizada
    Q-->>V: rol verificado
    V-->>A: acceso verificado
    A->>S: desactivar(comando)
    S->>P: buscarPorId(faqId)
    P->>D: SELECT faq
    D-->>P: consulta realizada
    P-->>S: faq encontrada
    S->>P: desactivar(faqId)
    P->>D: UPDATE faq
    D-->>P: faq desactivada
    P-->>S: faq desactivada
    S->>S: armarRespuesta(titulo, faqs)
    S-->>A: faq desactivada
    A-->>L: respuesta
    L->>E: enviarRespuesta(email, contenido)
    E->>C: entregar(email)
    C->>U: Correo con la respuesta
```
