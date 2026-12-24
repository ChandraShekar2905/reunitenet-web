package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    /** Spring Data writes the query from the method name: WHERE channel = ? ORDER BY notification_id DESC LIMIT 20. */
    List<NotificationEntity> findTop20ByChannelOrderByNotificationIdDesc(NotificationEntity.Channel channel);

    List<NotificationEntity> findByCaseIdAndChannelOrderByNotificationIdDesc(String caseId, NotificationEntity.Channel channel);
}
