package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.util.concurrent.BlockingQueue;

public class SmtpHandler implements Runnable {

    private final MailCredentials credentials;
    private final BlockingQueue<EmailTask> queue;
    private final SmtpSocketClient smtpClient;

    public SmtpHandler(MailCredentials credentials, MessageQueue messageQueue) {
        this.credentials = credentials;
        this.queue = messageQueue.getSmtpQueue();
        this.smtpClient = new SmtpSocketClient(credentials);
    }

    @Override
    public void run() {
        int processed = 0;
        while (!queue.isEmpty()) {
            EmailTask task = queue.poll();
            if (task != null) {
                try {
                    AppLogger.boxStart("SMTP - Enviando correo");
                    AppLogger.boxLine("Para", task.getTo());
                    AppLogger.boxLine("Asunto", task.getSubject());

                    smtpClient.sendEmail(task.getTo(), task.getSubject(), task.getBody());

                    AppLogger.boxEnd("SUCCESS", "Enviado a: " + task.getTo());
                    processed++;
                    AppLogger.incrementCounter("smtp_sent");
                } catch (Exception e) {
                    AppLogger.boxEnd("ERROR", "Fallo al enviar a: " + task.getTo());
                    queue.offer(task);
                }
            }
        }
        if (processed > 0) {
            AppLogger.success("SMTP", processed + " mensaje(s) enviado(s)");
        }
    }

    public static class EmailTask {
        private final String to;
        private final String subject;
        private final String body;

        public EmailTask(String to, String subject, String body) {
            this.to = to;
            this.subject = subject;
            this.body = body;
        }

        public String getTo() { return to; }
        public String getSubject() { return subject; }
        public String getBody() { return body; }
    }
}