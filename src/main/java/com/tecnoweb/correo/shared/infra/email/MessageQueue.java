package com.tecnoweb.correo.shared.infra.email;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class MessageQueue {

    private final BlockingQueue<SmtpHandler.EmailTask> smtpQueue;

    public MessageQueue() {
        this.smtpQueue = new LinkedBlockingQueue<>(1000);
    }

    public void addEmailTask(String to, String subject, String body) {
        SmtpHandler.EmailTask task = new SmtpHandler.EmailTask(to, subject, body);
        if (!smtpQueue.offer(task)) {
            throw new RuntimeException("Cola SMTP llena, no se pudo agregar mensaje");
        }
    }

    public BlockingQueue<SmtpHandler.EmailTask> getSmtpQueue() {
        return smtpQueue;
    }

    public int getSmtpQueueSize() {
        return smtpQueue.size();
    }

    public boolean isSmtpQueueEmpty() {
        return smtpQueue.isEmpty();
    }
}