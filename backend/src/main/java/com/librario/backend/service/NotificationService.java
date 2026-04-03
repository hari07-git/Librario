package com.librario.backend.service;

import com.librario.backend.dto.BorrowDtos;
import com.librario.backend.exception.NotFoundException;
import com.librario.backend.model.Notification;
import com.librario.backend.repository.NotificationRepository;
import com.librario.backend.security.UserPrincipal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public void createNotification(String recipient, String title, String message) {
        createNotification(recipient, title, message, "GENERAL", null);
    }

    public void createNotification(String recipient, String title, String message, String type, String linkPath) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .title(title)
                .message(message)
                .type(type == null || type.isBlank() ? "GENERAL" : type)
                .linkPath(linkPath)
                .createdAt(LocalDateTime.now())
                .read(false)
                .build());
    }

    public void createRoleNotification(String roleRecipient, String title, String message) {
        createNotification(roleRecipient, title, message);
    }

    public boolean hasRecentNotification(String recipient, String title, LocalDateTime createdAfter) {
        return notificationRepository.existsByRecipientAndTitleAndCreatedAtAfter(recipient, title, createdAfter);
    }

    public List<BorrowDtos.NotificationResponse> myNotifications() {
        UserPrincipal user = currentUser();
        Set<String> recipients = new LinkedHashSet<>();
        recipients.add(user.getUsername());
        recipients.addAll(user.getAuthorities().stream().map(Object::toString).toList());
        return notificationRepository.findByRecipientInOrderByCreatedAtDesc(recipients).stream()
                .map(notification -> new BorrowDtos.NotificationResponse(
                        notification.getId(),
                        notification.getTitle(),
                        notification.getMessage(),
                        notification.getType(),
                        notification.getLinkPath(),
                        notification.getCreatedAt(),
                        notification.getRead()
                ))
                .toList();
    }

    @Transactional
    public BorrowDtos.NotificationResponse markAsRead(Long id) {
        UserPrincipal user = currentUser();
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        boolean allowed = notification.getRecipient().equalsIgnoreCase(user.getUsername())
                || user.getAuthorities().stream().map(Object::toString).anyMatch(role -> role.equals(notification.getRecipient()));
        if (!allowed) {
            throw new NotFoundException("Notification not found.");
        }
        notification.setRead(true);
        return new BorrowDtos.NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getLinkPath(),
                notification.getCreatedAt(),
                notification.getRead()
        );
    }

    @Transactional
    public long markAllAsRead() {
        UserPrincipal user = currentUser();
        Set<String> recipients = new LinkedHashSet<>();
        recipients.add(user.getUsername());
        recipients.addAll(user.getAuthorities().stream().map(Object::toString).toList());

        List<Notification> list = notificationRepository.findByRecipientInOrderByCreatedAtDesc(recipients);
        long updated = 0;
        for (Notification n : list) {
            if (!Boolean.TRUE.equals(n.getRead())) {
                n.setRead(true);
                updated++;
            }
        }
        return updated;
    }

    private UserPrincipal currentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
