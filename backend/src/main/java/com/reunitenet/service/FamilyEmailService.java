package com.reunitenet.service;

import com.reunitenet.persistence.NotificationEntity;
import com.reunitenet.persistence.NotificationRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reading the e-mails written to a case's family. */
@Service
public class FamilyEmailService {
    private final NotificationRepository notifications;
    private final CaseService cases;

    public FamilyEmailService(NotificationRepository notifications, CaseService cases) {
        this.notifications = notifications;
        this.cases = cases;
    }

    /** Newest first. */
    @PreAuthorize("hasAuthority('VIEW_DATA')")
    @Transactional(readOnly = true)
    public List<NotificationEntity> forCase(String caseId) {
        cases.get(caseId);                                                 // 404 if there is no such case
        return notifications.findByCaseIdAndChannelOrderByNotificationIdDesc(caseId, NotificationEntity.Channel.EMAIL);
    }
}
