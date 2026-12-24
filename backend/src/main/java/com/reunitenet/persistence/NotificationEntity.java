package com.reunitenet.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One logged message. Alerts for staff and e-mails to families so far; the e-mail columns are null for alerts. */
@Entity
@Table(name = "notification")
public class NotificationEntity {
    public enum Channel { SMS, EMAIL, ALERT, SYSTEM }
    public enum Status { PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)      // Postgres numbers the rows
    private Long notificationId;
    private Instant loggedAt;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    private String caseId;
    private String message;

    private String recipient;
    private String subject;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String deliveredVia;
    private Instant sentAt;
    private String error;
    private int attempts;
    private Instant nextAttemptAt;                // null once it is sent or given up

    protected NotificationEntity() { }

    public static NotificationEntity alert(String caseId, String message, Instant at) {
        NotificationEntity n = new NotificationEntity();
        n.channel = Channel.ALERT;
        n.caseId = caseId;
        n.message = message;
        n.loggedAt = at;
        return n;
    }

    /** An e-mail waiting to be sent. */
    public static NotificationEntity email(String caseId, String recipient, String subject, String body, Instant at) {
        NotificationEntity n = new NotificationEntity();
        n.channel = Channel.EMAIL;
        n.status = Status.PENDING;
        n.caseId = caseId;
        n.recipient = recipient;
        n.subject = subject;
        n.message = body;
        n.loggedAt = at;
        n.nextAttemptAt = at;
        return n;
    }

    public void markSent(String via, Instant at) {
        status = Status.SENT;
        deliveredVia = via;
        sentAt = at;
        error = null;
        nextAttemptAt = null;
    }

    /** This attempt failed, but another will follow: it stays PENDING. */
    public void retryAt(Instant at, String reason) {
        nextAttemptAt = at;
        error = reason;
    }

    public void markFailed(String via, String reason) {
        status = Status.FAILED;
        deliveredVia = via;
        error = reason;
        nextAttemptAt = null;
    }

    public Long getNotificationId() { return notificationId; }
    public Instant getLoggedAt()    { return loggedAt; }
    public String getCaseId()       { return caseId; }
    public String getMessage()      { return message; }
    public String getRecipient()    { return recipient; }
    public String getSubject()      { return subject; }
    public Status getStatus()       { return status; }
    public String getDeliveredVia() { return deliveredVia; }
    public Instant getSentAt()      { return sentAt; }
    public String getError()        { return error; }
    public int getAttempts()        { return attempts; }
}
