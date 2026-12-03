package com.duc.crqa.notification.repository;

import com.duc.crqa.notification.entity.Notification;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    long countByRecipientIdAndReadFlagFalse(Long recipientId);

    /** Marks every unread notification of one user as read; returns how many changed. */
    @Modifying
    @Query("update Notification n set n.readFlag = true, n.readAt = :now "
            + "where n.recipient.id = :recipientId and n.readFlag = false")
    int markAllRead(@Param("recipientId") Long recipientId, @Param("now") LocalDateTime now);

    /** Deletes every notification of one user; returns how many were deleted. */
    @Modifying
    @Query("delete from Notification n where n.recipient.id = :recipientId")
    int deleteAllForRecipient(@Param("recipientId") Long recipientId);
}
