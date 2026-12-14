package com.borrowbox.service;

import com.borrowbox.dto.CommonDtos;
import com.borrowbox.dto.ProductDtos;
import com.borrowbox.entity.Notification;
import com.borrowbox.entity.User;
import com.borrowbox.enums.NotificationType;
import com.borrowbox.exception.ForbiddenException;
import com.borrowbox.exception.ResourceNotFoundException;
import com.borrowbox.repository.NotificationRepository;
import com.borrowbox.security.SecurityUtils;
import com.borrowbox.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final DtoMapper dtoMapper;

    public NotificationService(NotificationRepository notificationRepository, DtoMapper dtoMapper) {
        this.notificationRepository = notificationRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public void createNotification(User recipient, String title, String message, NotificationType type, Long referenceId) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(type);
        notification.setReferenceId(referenceId);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    public ProductDtos.PagedResponse<CommonDtos.NotificationDto> getMyNotifications(int page, int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<Notification> result = notificationRepository.findByUserUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return new ProductDtos.PagedResponse<>(
                result.getContent().stream().map(dtoMapper::toNotificationDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }

    public long getUnreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.countByUserUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public CommonDtos.NotificationDto markAsRead(Long notificationId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException("You cannot modify another user's notification");
        }
        notification.setRead(true);
        return dtoMapper.toNotificationDto(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.markAllAsRead(userId);
    }
}
