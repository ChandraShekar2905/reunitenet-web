package com.reunitenet.web;

import com.reunitenet.persistence.NotificationEntity;

import java.time.Instant;

/** One alert, e.g. "Mohammad Rahman: 1 new possible match, best ...", and the case it is about. */
public record AlertView(long id, Instant at, String caseId, String message) {

    static AlertView of(NotificationEntity n) {
        return new AlertView(n.getNotificationId(), n.getLoggedAt(), n.getCaseId(), n.getMessage());
    }
}
