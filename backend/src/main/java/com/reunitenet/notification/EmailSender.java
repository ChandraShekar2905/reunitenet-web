package com.reunitenet.notification;

import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;

/** Sends queued e-mails in the background and records how it went. */
@Component
public class EmailSender {
    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

    private final NotificationRepository notifications;
    private final EmailGatewayAPI gateway;
    private final Clock clock;

    public EmailSender(NotificationRepository notifications, EmailGatewayAPI gateway, Clock clock) {
        this.notifications = notifications;
        this.gateway = gateway;
        this.clock = clock;
    }

    /**
     * AFTER_COMMIT: never sends news of a change that was rolled back.
     * Async: runs on another thread, so the coordinator's request does not wait for a mail server.
     * No transaction around it: a slow mail server must not hold a database connection. Each repository call
     * below is its own short transaction.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onQueued(EmailQueued queued) {
        notifications.findById(queued.notificationId()).ifPresent(this::send);
    }

    private void send(NotificationEntity email) {
        try {
            gateway.send(email.getRecipient(), email.getSubject(), email.getMessage());
            email.markSent(gateway.getName(), clock.instant());
        } catch (RuntimeException e) {
            log.warn("E-mail {} for {} could not be sent ({})", email.getNotificationId(), email.getCaseId(),
                    e.getClass().getSimpleName());
            email.markFailed(gateway.getName(), e.getMessage());
        }
        notifications.save(email);
    }
}
