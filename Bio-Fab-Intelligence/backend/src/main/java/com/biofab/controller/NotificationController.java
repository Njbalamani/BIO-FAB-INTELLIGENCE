package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Notification;
import com.biofab.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public ApiResponse<PageResponse<Notification>> list(@AuthenticationPrincipal com.biofab.security.UserPrincipal principal,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size,
                                                        @RequestParam(required = false) Boolean unread) {
        var pageable = PageRequest.of(page, size);
        if (Boolean.TRUE.equals(unread)) {
            return ApiResponse.ok(PageResponse.of(
                    repo.findByUserIdAndReadFalseOrderByCreatedAtDesc(principal.getId(), pageable)));
        }
        return ApiResponse.ok(PageResponse.of(
                repo.findByUserIdOrderByCreatedAtDesc(principal.getId(), pageable)));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount(@AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        return ApiResponse.ok(Map.of("count", repo.countByUserIdAndReadFalse(principal.getId())));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<Notification> markRead(@PathVariable Long id,
                                              @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Notification n = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Notification", id));
        if (n.getUser() != null && !n.getUser().getId().equals(principal.getId())) {
            throw new com.biofab.common.exception.ApiException("Not your notification",
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
        n.setRead(true);
        return ApiResponse.ok("Marked as read", repo.save(n));
    }

    @PatchMapping("/read-all")
    public ApiResponse<Map<String, Object>> markAllRead(@AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        var unread = repo.findByUserIdAndReadFalseOrderByCreatedAtDesc(principal.getId(), PageRequest.of(0, 1000));
        unread.forEach(n -> n.setRead(true));
        repo.saveAll(unread.getContent());
        return ApiResponse.ok(Map.of("updated", unread.getNumberOfElements()));
    }
}
