
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.hirehub.dto.NotificationResponse;
import com.hirehub.entity.Notification;
import com.hirehub.entity.User;
import com.hirehub.repository.NotificationRepository;
import com.hirehub.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User createUser() {
        User user = new User();
        user.setId(1L);
        user.setName("Test Candidate");
        user.setEmail("candidate@example.com");
        user.setRole("CANDIDATE");
        return user;
    }

    private Notification createNotification(Long id, boolean read) {
        Notification notification = new Notification();
        notification.setId(id);
        notification.setRecipient(createUser());
        notification.setMessage("Your application status has been updated");
        notification.setType("APPLICATION_UPDATE");
        notification.setRead(read);
        notification.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30));
        return notification;
    }

    // =========================
    // CREATE NOTIFICATION TESTS
    // =========================

    @Test
    void createNotificationSuccessfully() {
        User recipient = createUser();

        notificationService.createNotification(
                recipient, "Application received", "APPLICATION");

        verify(notificationRepository).save(any(Notification.class));

        var captor = org.mockito.ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification saved = captor.getValue();

        assertEquals(recipient, saved.getRecipient());
        assertEquals("Application received", saved.getMessage());
        assertEquals("APPLICATION", saved.getType());
        assertFalse(saved.isRead());
    }

    // =========================
    // GET NOTIFICATIONS TESTS
    // =========================

    @Test
    void getMyNotificationsShouldReturnMappedResponse() {
        Notification notification = createNotification(10L, false);

        when(notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(notification));

        List<NotificationResponse> result =
                notificationService.getMyNotifications(1L);

        assertEquals(1, result.size());

        NotificationResponse response = result.get(0);

        assertEquals(10L, response.getId());
        assertEquals(notification.getMessage(), response.getMessage());
        assertEquals(notification.getType(), response.getType());
        assertFalse(response.isRead());
        assertEquals(notification.getCreatedAt(), response.getCreatedAt());
    }

    @Test
    void getMyNotificationsShouldReturnEmptyList() {
        when(notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of());

        List<NotificationResponse> result =
                notificationService.getMyNotifications(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getMyNotificationsShouldMapMultipleNotifications() {
        Notification first = createNotification(10L, false);
        Notification second = createNotification(11L, true);
        second.setMessage("Interview scheduled");

        when(notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(first, second));

        List<NotificationResponse> result =
                notificationService.getMyNotifications(1L);

        assertEquals(2, result.size());
        assertEquals(10L, result.get(0).getId());
        assertEquals(11L, result.get(1).getId());
        assertEquals("Interview scheduled", result.get(1).getMessage());
        assertTrue(result.get(1).isRead());
    }

    @Test
    void getMyNotificationsShouldUseCorrectRecipientId() {
        when(notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(5L))
                .thenReturn(List.of());

        notificationService.getMyNotifications(5L);

        verify(notificationRepository)
                .findByRecipientIdOrderByCreatedAtDesc(5L);
    }

    // =========================
    // UNREAD COUNT TESTS
    // =========================

    @Test
    void getUnreadCountShouldReturnRepositoryCount() {
        when(notificationRepository
                .countByRecipientIdAndIsReadFalse(1L))
                .thenReturn(5L);

        long result = notificationService.getUnreadCount(1L);

        assertEquals(5L, result);
        verify(notificationRepository)
                .countByRecipientIdAndIsReadFalse(1L);
    }

    // =========================
    // MARK AS READ TESTS
    // =========================

    @Test
    void markAsReadSuccessfully() {
        Notification notification = createNotification(10L, false);

        when(notificationRepository.findById(10L))
                .thenReturn(Optional.of(notification));

        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationResponse result =
                notificationService.markAsRead(10L, 1L);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertTrue(result.isRead());

        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsReadShouldThrowWhenNotificationDoesNotExist() {
        when(notificationRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> notificationService.markAsRead(10L, 1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    @Test
    void markAsReadShouldRejectDifferentRecipient() {
        Notification notification = createNotification(10L, false);

        when(notificationRepository.findById(10L))
                .thenReturn(Optional.of(notification));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> notificationService.markAsRead(10L, 2L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());

        assertFalse(notification.isRead());

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    // =========================
    // MARK ALL AS READ TESTS
    // =========================

    @Test
    void markAllAsReadSuccessfully() {
        Notification first = createNotification(10L, false);
        Notification second = createNotification(11L, false);

        when(notificationRepository
                .findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(first, second));

        int result = notificationService.markAllAsRead(1L);

        assertEquals(2, result);
        assertTrue(first.isRead());
        assertTrue(second.isRead());

        verify(notificationRepository).saveAll(anyList());
    }

    @Test
    void markAllAsReadShouldReturnZeroWhenNoUnreadNotificationsExist() {
        when(notificationRepository
                .findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(1L))
                .thenReturn(List.of());

        int result = notificationService.markAllAsRead(1L);

        assertEquals(0, result);

        verify(notificationRepository).saveAll(anyList());
    }

    @Test
    void markAllAsReadShouldUseCorrectRecipientId() {
        when(notificationRepository
                .findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(5L))
                .thenReturn(List.of());

        notificationService.markAllAsRead(5L);

        verify(notificationRepository)
                .findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(5L);
    }
}
