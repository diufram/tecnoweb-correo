package com.tecnoweb.correo.shared.core.email;

public class EmailMessage {

    private final String from;
    private final String subject;
    private final String body;

    public EmailMessage(String from, String subject, String body) {
        this.from = from;
        this.subject = subject;
        this.body = body;
    }

    public String getFrom() {
        return from;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }
}
