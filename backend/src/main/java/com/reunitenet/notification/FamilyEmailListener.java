package com.reunitenet.notification;

import com.reunitenet.model.MissingPersonReport;
import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Observer pattern - concrete observer: writes the family an e-mail when a match is confirmed or the case is closed.
 * It only saves the e-mail (as PENDING), in the case change's own transaction, so both are stored or neither is.
 * EmailSender sends it after the commit. This is known as a transactional outbox.
 */
@Component
public class FamilyEmailListener {
    private final NotificationRepository notifications;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public FamilyEmailListener(NotificationRepository notifications, ApplicationEventPublisher events, Clock clock) {
        this.notifications = notifications;
        this.events = events;
        this.clock = clock;
    }

    private record News(String subject, String text) { }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onStatusChanged(CaseStatusChanged change) {
        MissingPersonReport r = change.report();
        String name = r.profile().getFullName();
        // Never says where the person is: nobody has checked who filed the report.
        // The subject leaves out the name too, because phones show subjects on the lock screen.
        News news = switch (change.status()) {
            case CONFIRMED -> new News("Match confirmed for " + change.caseId(),
                    "A match for " + name + " has been confirmed. Please contact the relief team to arrange the next steps.");
            case REUNITED -> new News("Reunited: " + change.caseId() + " is now closed",
                    name + " has been reunited, and the case is now closed.");
            case OPEN, POSSIBLE_MATCH -> null;
        };
        if (news == null || r.reporterEmail().isEmpty()) return;

        String body = "Hello " + r.reporterName() + ",\n\n" + news.text()
                + "\n\nYour case number is " + change.caseId() + ".\n\nReuniteNet relief operations";
        NotificationEntity email = notifications.save(NotificationEntity.email(change.caseId(), r.reporterEmail(),
                news.subject(), body, clock.instant()));
        events.publishEvent(new EmailQueued(email.getNotificationId()));
    }
}
