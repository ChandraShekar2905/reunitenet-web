package com.reunitenet.service;

import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/** Alerts for staff, stored in the notification table with channel ALERT. */
@Service
@Transactional
public class AlertService {
    private final NotificationRepository notifications;
    private final Clock clock;

    public AlertService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    /** Called by the system, not by a user, so it needs no permission. */
    public void raise(String caseId, String message) {
        notifications.save(NotificationEntity.alert(caseId, message, clock.instant()));
    }

    /** The 20 latest alerts, newest first. */
    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<NotificationEntity> recent() {
        return notifications.findTop20ByChannelOrderByNotificationIdDesc(NotificationEntity.Channel.ALERT);
    }
}
