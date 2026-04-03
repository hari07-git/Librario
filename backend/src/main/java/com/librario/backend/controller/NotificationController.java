package com.librario.backend.controller;

import com.librario.backend.dto.BorrowDtos;
import com.librario.backend.service.NotificationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/me")
    public List<BorrowDtos.NotificationResponse> myNotifications() {
        return notificationService.myNotifications();
    }

    @PostMapping("/{notificationId}/read")
    public BorrowDtos.NotificationResponse markAsRead(@PathVariable Long notificationId) {
        return notificationService.markAsRead(notificationId);
    }

    @PostMapping("/read-all")
    public com.librario.backend.dto.ApiResponse markAllAsRead() {
        long count = notificationService.markAllAsRead();
        return new com.librario.backend.dto.ApiResponse("Marked " + count + " notifications as read.");
    }
}
