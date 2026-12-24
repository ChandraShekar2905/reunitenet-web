package com.reunitenet.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {

    /** Spring Data writes the query from the method name: WHERE channel = ? ORDER BY notification_id DESC LIMIT 20. */
    List<NotificationEntity> findTop20ByChannelOrderByNotificationIdDesc(NotificationEntity.Channel channel);

    List<NotificationEntity> findByCaseIdAndChannelOrderByNotificationIdDesc(String caseId, NotificationEntity.Channel channel);

    /** Ids of e-mails that may be tried now, oldest first. */
    @Query("select n.notificationId from NotificationEntity n where n.status = PENDING and n.nextAttemptAt <= :now "
            + "order by n.notificationId limit 50")
    List<Long> findDue(Instant now);

    /**
     * Counts one attempt and reserves the e-mail until leaseEnd. Returns 1 for the caller that got it, 0 if it is
     * not waiting, not due, or another thread was faster (the database runs the two UPDATEs one after the other).
     */
    @Modifying
    @Transactional
    @Query("update NotificationEntity n set n.attempts = n.attempts + 1, n.nextAttemptAt = :leaseEnd "
            + "where n.notificationId = :id and n.status = PENDING and n.nextAttemptAt <= :now and n.attempts < :max")
    int claim(Long id, int max, Instant now, Instant leaseEnd);

    /** Gives up on e-mails whose last attempt never reported back, because the app stopped halfway. */
    @Modifying
    @Transactional
    @Query("update NotificationEntity n set n.status = FAILED, n.nextAttemptAt = null, n.error = 'The last attempt was interrupted' "
            + "where n.status = PENDING and n.nextAttemptAt <= :now and n.attempts >= :max")
    int failLost(int max, Instant now);
}
