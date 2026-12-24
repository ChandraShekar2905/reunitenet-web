package com.reunitenet.notification;

import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Sends queued e-mails in the background and records how it went. Each is tried up to three times.
 * No transaction around sending: a slow mail server must not hold a database connection. Each repository call
 * is its own short transaction.
 */
@Component
public class EmailSender {
    static final int MAX_ATTEMPTS = 3;
    /** How long an attempt may take. After that it counts as lost (the app stopped halfway) and is tried again. */
    private static final Duration LEASE = Duration.ofMinutes(5);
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
     * First attempt, at once. AFTER_COMMIT: never sends news of a change that was rolled back.
     * Async: runs on another thread, so the coordinator's request does not wait for a mail server.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onQueued(EmailQueued queued) {
        attempt(queued.notificationId());
    }

    /** Later attempts: once at startup, then after every pause, for whatever is still waiting and due. */
    @Scheduled(fixedDelayString = "${reunitenet.email.retry-interval}")
    public void retryDue() {
        Instant now = clock.instant();
        notifications.failLost(MAX_ATTEMPTS, now);
        notifications.findDue(now).forEach(this::attempt);
    }

    private void attempt(Long id) {
        // Claiming is one UPDATE that only one caller can win, so two threads never send the same e-mail at once.
        Instant now = clock.instant();
        if (notifications.claim(id, MAX_ATTEMPTS, now, now.plus(LEASE)) == 0) return;
        notifications.findById(id).ifPresent(this::send);
    }

    private void send(NotificationEntity email) {
        try {
            gateway.send(email.getRecipient(), email.getSubject(), email.getMessage());
            email.markSent(gateway.getName(), clock.instant());
        } catch (RuntimeException e) {
            boolean last = email.getAttempts() >= MAX_ATTEMPTS;
            log.warn("E-mail {} for {}: attempt {} of {} failed ({})", email.getNotificationId(), email.getCaseId(),
                    email.getAttempts(), MAX_ATTEMPTS, e.getClass().getSimpleName());
            if (last) email.markFailed(gateway.getName(), e.getMessage());
            else email.retryAt(clock.instant().plus(pauseAfter(email.getAttempts())), e.getMessage());
        }
        notifications.save(email);
    }

    /** One minute after the first failure, five after the second: a server in trouble gets time to recover. */
    private static Duration pauseAfter(int attempts) { return Duration.ofMinutes(attempts == 1 ? 1 : 5); }
}
