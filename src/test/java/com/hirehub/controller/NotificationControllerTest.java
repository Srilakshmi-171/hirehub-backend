
package com.hirehub.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.hirehub.dto.NotificationResponse;
import com.hirehub.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationController notificationController;

    private MockMvc mockMvc;

    private UsernamePasswordAuthenticationToken authentication;

    private final Long userId = 42L;

    private NotificationResponse notification;

    @BeforeEach
    void setUp() {

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(notificationController)
                .setMessageConverters(
                        new org.springframework.http.converter.json
                                .MappingJackson2HttpMessageConverter(
                                        objectMapper))
                .build();

        authentication = new UsernamePasswordAuthenticationToken(
                userId,
                null
        );

        notification = new NotificationResponse();
        notification.setId(100L);
        notification.setMessage("Your application has been shortlisted");
        notification.setType("APPLICATION_UPDATE");
        notification.setRead(false);
        notification.setCreatedAt(
                LocalDateTime.of(2026, 12, 9, 10, 30));
    }

    // GET ALL NOTIFICATIONS

    @Test
    void getMyNotifications_shouldReturnNotifications() throws Exception {

        when(notificationService.getMyNotifications(userId))
                .thenReturn(List.of(notification));

        mockMvc.perform(get("/api/notifications")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].message")
                        .value("Your application has been shortlisted"))
                .andExpect(jsonPath("$[0].type")
                        .value("APPLICATION_UPDATE"))
                .andExpect(jsonPath("$[0].read").value(false))
                .andExpect(jsonPath("$[0].createdAt[0]").value(2026))
.andExpect(jsonPath("$[0].createdAt[1]").value(12))
.andExpect(jsonPath("$[0].createdAt[2]").value(9))
.andExpect(jsonPath("$[0].createdAt[3]").value(10))
.andExpect(jsonPath("$[0].createdAt[4]").value(30));

        verify(notificationService).getMyNotifications(userId);
    }

    @Test
    void getMyNotifications_shouldReturnEmptyList() throws Exception {

        when(notificationService.getMyNotifications(userId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notifications")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(notificationService).getMyNotifications(userId);
    }

    @Test
    void getMyNotifications_shouldPassAuthenticatedUserId()
            throws Exception {

        when(notificationService.getMyNotifications(userId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notifications")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(notificationService).getMyNotifications(userId);
    }

    // GET UNREAD COUNT

    @Test
    void getUnreadCount_shouldReturnUnreadCount() throws Exception {

        when(notificationService.getUnreadCount(userId))
                .thenReturn(5L);

        mockMvc.perform(get("/api/notifications/unread-count")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(5));

        verify(notificationService).getUnreadCount(userId);
    }

    @Test
    void getUnreadCount_shouldReturnZeroWhenNoUnreadNotifications()
            throws Exception {

        when(notificationService.getUnreadCount(userId))
                .thenReturn(0L);

        mockMvc.perform(get("/api/notifications/unread-count")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(0));

        verify(notificationService).getUnreadCount(userId);
    }

    // MARK ONE NOTIFICATION AS READ

    @Test
    void markAsRead_shouldReturnUpdatedNotification() throws Exception {

        notification.setRead(true);

        when(notificationService.markAsRead(100L, userId))
                .thenReturn(notification);

        mockMvc.perform(patch("/api/notifications/100/read")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.message")
                        .value("Your application has been shortlisted"))
                .andExpect(jsonPath("$.read").value(true));

        verify(notificationService).markAsRead(100L, userId);
    }

    @Test
    void markAsRead_shouldPassNotificationIdAndUserId()
            throws Exception {

        when(notificationService.markAsRead(200L, userId))
                .thenReturn(notification);

        mockMvc.perform(patch("/api/notifications/200/read")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(notificationService).markAsRead(200L, userId);
    }

    // MARK ALL NOTIFICATIONS AS READ

    @Test
    void markAllAsRead_shouldReturnUpdatedNotificationCount()
            throws Exception {

        when(notificationService.markAllAsRead(userId))
                .thenReturn(5);

        mockMvc.perform(patch("/api/notifications/read-all")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(5));

        verify(notificationService).markAllAsRead(userId);
    }

    @Test
    void markAllAsRead_shouldReturnZeroWhenNoUnreadNotifications()
            throws Exception {

        when(notificationService.markAllAsRead(userId))
                .thenReturn(0);

        mockMvc.perform(patch("/api/notifications/read-all")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(0));

        verify(notificationService).markAllAsRead(userId);
    }
}
