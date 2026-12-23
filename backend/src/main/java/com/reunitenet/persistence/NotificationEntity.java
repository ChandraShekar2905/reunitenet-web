package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One logged message. Only alerts are written so far; e-mail and SMS will use the same table. */
@Entity
@Table(name = "notification")
public class NotificationEntity {
    public enum Channel { SMS, EMAIL, ALERT, SYSTEM }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)      // Postgres numbers the rows
    private Long notificationId;
    private Instant loggedAt;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String caseId;
    private String message;

    protected NotificationEntity() { }

    public static NotificationEntity alert(String caseId, String message, Instant at) {
        NotificationEntity n = new NotificationEntity();
        n.channel = Channel.ALERT;
        n.caseId = caseId;
        n.message = message;
        n.loggedAt = at;
        return n;
    }

    public Long getNotificationId() { return notificationId; }
    public Instant getLoggedAt()    { return loggedAt; }
    public String getCaseId()       { return caseId; }
    public String getMessage()      { return message; }
}
