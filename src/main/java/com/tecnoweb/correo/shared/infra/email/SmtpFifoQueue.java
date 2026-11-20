package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory strict FIFO (First-In, First-Out) outgoing mail queue.
 * <p>
 * All outgoing emails (command responses, errors, help guides, ticket threads, and assignment alerts)
 * are enqueued at the tail of this queue. The head of the queue is only removed once the SMTP server
 * confirms delivery (or rejects a malformed recipient with a permanent 550/553 error). If the SMTP server
 * is unreachable or drops the connection, the failed email stays at the head of the queue and a background
 * scheduled task retries delivery in strict arrival order.
 */
public class SmtpFifoQueue {

    private static final String LOG_SOURCE = "MAIL_QUEUE";
    private static volatile SmtpFifoQueue instance;

    private final Queue<QueuedEmail> queue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean processing = new AtomicBoolean(false);
    private final SmtpSocketClient smtpSocketClient;

    public SmtpFifoQueue(SmtpSocketClient smtpSocketClient) {
        this.smtpSocketClient = smtpSocketClient;
    }

    public static SmtpFifoQueue getInstance() {
        if (instance == null) {
            synchronized (SmtpFifoQueue.class) {
                if (instance == null) {
                    instance = new SmtpFifoQueue(new SmtpSocketClient(new MailCredentials()));
                }
            }
        }
        return instance;
    }

    /**
     * Appends an outgoing email to the tail of the FIFO queue and attempts immediate sequential delivery
     * if the head of the queue is not already waiting for a scheduled retry after a transient failure.
     */
    public void enqueue(QueuedEmail email) {
        if (email == null) {
            return;
        }
        queue.offer(email);
        int pending = queue.size();
        AppLogger.info(
                LOG_SOURCE,
                "Correo #" + email.getSequenceId()
                        + " encolado en FIFO -> Para: " + email.getRecipientEmail()
                        + " | Asunto: \"" + email.getSubject() + "\""
                        + " (en cola: " + pending + ")");

        QueuedEmail head = queue.peek();
        if (head != null && head.getAttempts() == 0) {
            processQueue();
        }
    }

    /**
     * Processes queued emails sequentially from the head of the FIFO queue.
     * Stops immediately on the first transient server/network error so the failed email remains at the head
     * and no newer email jumps ahead of it.
     */
    public void processQueue() {
        if (queue.isEmpty()) {
            return;
        }
        if (!processing.compareAndSet(false, true)) {
            return;
        }

        try {
            while (!queue.isEmpty()) {
                QueuedEmail head = queue.peek();
                if (head == null) {
                    break;
                }

                int nextAttempt = head.getAttempts() + 1;
                if (nextAttempt > 1) {
                    AppLogger.info(
                            LOG_SOURCE,
                            "Reintentando envio de correo #" + head.getSequenceId()
                                    + " (1ro en cola FIFO, intento #" + nextAttempt + ")"
                                    + " -> Para: " + head.getRecipientEmail()
                                    + " | Asunto: \"" + head.getSubject() + "\"");
                }

                SmtpSocketClient.DeliveryResult result = smtpSocketClient.deliver(head);
                if (result.isSuccess()) {
                    queue.poll();
                    AppLogger.success(
                            LOG_SOURCE,
                            "Correo #" + head.getSequenceId() + " entregado a " + head.getRecipientEmail()
                                    + " | Pendientes en cola FIFO: " + queue.size());
                } else if (result.isPermanentError()) {
                    queue.poll();
                    AppLogger.error(
                            LOG_SOURCE,
                            "Correo #" + head.getSequenceId()
                                    + " descartado de la cola FIFO por rechazo permanente para "
                                    + head.getRecipientEmail() + ": " + result.errorMessage());
                } else {
                    int attempts = head.incrementAttempts();
                    head.setLastError(result.errorMessage());
                    AppLogger.warning(
                            LOG_SOURCE,
                            "Servidor SMTP no disponible (" + result.errorMessage() + "). "
                                    + "Correo #" + head.getSequenceId() + " para " + head.getRecipientEmail()
                                    + " permanece 1ro en cola FIFO (intentos: " + attempts
                                    + ", pendientes en cola: " + queue.size()
                                    + "). Se reintentara automaticamente.");
                    break;
                }
            }
        } finally {
            processing.set(false);
        }
    }

    public int size() {
        return queue.size();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public List<QueuedEmail> snapshot() {
        return List.copyOf(queue);
    }

    public void clear() {
        queue.clear();
    }
}
