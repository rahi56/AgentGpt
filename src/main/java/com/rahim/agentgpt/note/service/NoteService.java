package com.rahim.agentgpt.note.service;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.note.dto.NoteRequest;
import com.rahim.agentgpt.note.dto.NoteResponse;
import com.rahim.agentgpt.note.entity.Note;
import com.rahim.agentgpt.note.exception.NoteNotFoundException;
import com.rahim.agentgpt.note.repository.NoteRepository;
import com.rahim.agentgpt.user.entity.User;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_CONTENT_LENGTH = 10000;

    private final NoteRepository noteRepository;
    private final CurrentUserProvider currentUserProvider;

    public NoteService(NoteRepository noteRepository, CurrentUserProvider currentUserProvider) {
        this.noteRepository = noteRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public NoteResponse createNote(NoteRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Note request must not be null");
        }
        User user = currentUserProvider.getCurrentUser();
        String title = validateTitle(request.title());
        String content = validateContent(request.content());
        Note saved = noteRepository.save(new Note(user, title, content));
        return NoteResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes() {
        Long userId = currentUserProvider.getCurrentUserId();
        return noteRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse getNoteById(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Note note = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoteNotFoundException(id));
        return NoteResponse.from(note);
    }

    @Transactional
    public NoteResponse updateNote(Long id, String title, String content) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Note note = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoteNotFoundException(id));

        if (title != null) {
            note.setTitle(validateTitle(title));
        }
        if (content != null) {
            note.setContent(validateContent(content));
        }

        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(Long id) {
        validateId(id);
        Long userId = currentUserProvider.getCurrentUserId();
        Note note = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoteNotFoundException(id));
        noteRepository.delete(note);
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Note id must be a positive integer");
        }
    }

    private String validateTitle(String rawTitle) {
        if (rawTitle == null || rawTitle.isBlank()) {
            throw new IllegalArgumentException("Note title is required");
        }
        String trimmed = rawTitle.trim();
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("Note title must not exceed " + MAX_TITLE_LENGTH + " characters");
        }
        return trimmed;
    }

    private String validateContent(String rawContent) {
        if (rawContent == null || rawContent.isBlank()) {
            throw new IllegalArgumentException("Note content is required");
        }
        String trimmed = rawContent.trim();
        if (trimmed.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("Note content must not exceed " + MAX_CONTENT_LENGTH + " characters");
        }
        return trimmed;
    }
}
