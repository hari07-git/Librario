package com.librario.backend.repository;

import com.librario.backend.model.Notification;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    void deleteByRecipientIgnoreCase(String recipient);

    List<Notification> findByRecipientInOrderByCreatedAtDesc(Collection<String> recipients);

    boolean existsByRecipientAndTitleAndCreatedAtAfter(String recipient, String title, LocalDateTime createdAt);
}
