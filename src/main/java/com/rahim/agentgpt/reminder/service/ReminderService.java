package com.rahim.agentgpt.reminder.service;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.reminder.dto.ReminderRequest;
import com.rahim.agentgpt.reminder.dto.ReminderResponse;
import com.rahim.agentgpt.reminder.entity.Reminder;
import com.rahim.agentgpt.reminder.entity.ReminderStatus;
import com.rahim.agentgpt.reminder.exception.ReminderNotFoundException;
import com.rahim.agentgpt.reminder.repository.ReminderRepository;
import com.rahim.agentgpt.user.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final ReminderRepository reminderRepository;
    private final CurrentUserProvider currentUserProvider;

    public ReminderService(ReminderRepository reminderRepository, CurrentUserProvider currentUserProvider) {
        this.reminderRepository = reminderRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public ReminderResponse createReminder(ReminderRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Reminder request must not be null");
        }
        String title = validateTitle(request.title());
        String description = validateDescription(request.description());
        LocalDateTime dateTime = request.reminderDateTime();
        if (dateTime == null) {
            throw new IllegalArgumentException("Reminder date/time is required");
        }
        if (dateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Reminder date/time must be in the future");
        }

        User user = currentUserProvider.getCurrentUser();
        Reminder saved = reminderRepository.save(
                new Reminder(user, title, description, dateTime, ReminderStatus.SCHEDULED)
        );
        return ReminderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> listReminders() {
        Long userId = currentUserProvider.getCurrentUserId();
        return reminderRepository.findByUserIdOrderByReminderDateTimeAsc(userId).stream()
                .map(ReminderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReminderResponse getReminderById(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Reminder reminder = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ReminderNotFoundException(id));
        return ReminderResponse.from(reminder);
    }

    @Transactional
    public void deleteReminder(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Reminder reminder = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ReminderNotFoundException(id));
        reminderRepository.delete(reminder);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Reminder id must be a positive integer");
        }
    }

    private String validateTitle(String rawTitle) {
        if (rawTitle == null || rawTitle.isBlank()) {
            throw new IllegalArgumentException("Reminder title is required");
        }
        String trimmed = rawTitle.trim();
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("Reminder title must not exceed " + MAX_TITLE_LENGTH + " characters");
        }
        return trimmed;
    }

    private String validateDescription(String rawDescription) {
        if (rawDescription == null) {
            return null;
        }
        String trimmed = rawDescription.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Reminder description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters"
            );
        }
        return trimmed;
    }
}
