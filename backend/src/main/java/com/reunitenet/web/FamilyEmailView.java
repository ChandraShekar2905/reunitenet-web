package com.reunitenet.web;

import com.reunitenet.persistence.NotificationEntity;

import java.time.Instant;

/** One e-mail to the family. status: PENDING, SENT or FAILED; deliveredVia: "simulated" when nothing really left. */
public record FamilyEmailView(Long id, String recipient, String subject, String body, String status,
                              String deliveredVia, Instant queuedAt, Instant sentAt) {
    static FamilyEmailView of(NotificationEntity n) {
        return new FamilyEmailView(n.getNotificationId(), n.getRecipient(), n.getSubject(), n.getMessage(),
                n.getStatus().name(), n.getDeliveredVia(), n.getLoggedAt(), n.getSentAt());
    }
}
