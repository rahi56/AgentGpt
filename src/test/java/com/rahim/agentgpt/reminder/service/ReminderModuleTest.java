package com.rahim.agentgpt.reminder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.reminder.dto.ReminderResponse;
import com.rahim.agentgpt.reminder.entity.Reminder;
import com.rahim.agentgpt.reminder.entity.ReminderStatus;
import com.rahim.agentgpt.reminder.exception.ReminderNotFoundException;
import com.rahim.agentgpt.reminder.repository.ReminderRepository;
import com.rahim.agentgpt.user.entity.Role;
import com.rahim.agentgpt.user.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderModuleTest {

    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ReminderService reminderService;
    private ReminderTool reminderTool;
    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Rahim", "rahim@example.com", "hash", Role.USER);
        user.setId(10L);
        lenient().when(currentUserProvider.getCurrentUserId()).thenReturn(10L);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(user);
        reminderService = new ReminderService(reminderRepository, currentUserProvider);
        reminderTool = new ReminderTool(reminderService);
    }

    @Test
    void createsListsGetsAndDeletesReminderWithNoNotificationClaim() {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        Reminder saved = new Reminder(user, "Standup", "Daily sync", future, ReminderStatus.SCHEDULED);
        saved.setId(3L);
        saved.setCreatedAt(LocalDateTime.now());
        saved.setUpdatedAt(LocalDateTime.now());

        when(reminderRepository.save(any(Reminder.class))).thenReturn(saved);
        when(reminderRepository.findByUserIdOrderByReminderDateTimeAsc(10L)).thenReturn(List.of(saved));
        when(reminderRepository.findByIdAndUserId(3L, 10L)).thenReturn(Optional.of(saved));

        Map<String, Object> created = reminderTool.execute(Map.of(
                "operation", "CREATE",
                "title", "Standup",
                "description", "Daily sync",
                "reminderDateTime", future.toString()
        ));
        assertEquals(false, created.get("notificationSent"));
        assertEquals(3L, ((ReminderResponse) created.get("reminder")).id());

        assertEquals(1, reminderTool.execute(Map.of("operation", "LIST")).get("count"));
        assertEquals(3L, ((ReminderResponse) reminderTool.execute(Map.of("operation", "GET", "id", 3)).get("reminder")).id());

        reminderTool.execute(Map.of("operation", "DELETE", "id", 3));
        verify(reminderRepository).delete(saved);
    }

    @Test
    void rejectsPastDateAndPreventsCrossUserAccess() {
        String past = LocalDateTime.now().minusDays(1).toString();
        assertThrows(
                IllegalArgumentException.class,
                () -> reminderTool.execute(Map.of("operation", "CREATE", "title", "Late", "reminderDateTime", past))
        );

        when(reminderRepository.findByIdAndUserId(77L, 10L)).thenReturn(Optional.empty());
        assertThrows(
                ReminderNotFoundException.class,
                () -> reminderTool.execute(Map.of("operation", "GET", "id", 77))
        );
    }
}
