package com.rahim.agentgpt.note.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.note.dto.NoteRequest;
import com.rahim.agentgpt.note.dto.NoteResponse;
import com.rahim.agentgpt.note.entity.Note;
import com.rahim.agentgpt.note.exception.NoteNotFoundException;
import com.rahim.agentgpt.note.repository.NoteRepository;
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
class NotesModuleTest {

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private NoteService noteService;
    private NotesTool notesTool;
    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Rahim", "rahim@example.com", "hash", Role.USER);
        user.setId(10L);
        lenient().when(currentUserProvider.getCurrentUserId()).thenReturn(10L);
        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(user);
        noteService = new NoteService(noteRepository, currentUserProvider);
        notesTool = new NotesTool(noteService);
    }

    @Test
    void performsCrudScopedToAuthenticatedUser() {
        Note saved = new Note(user, "Ideas", "Build AgentGPT");
        saved.setId(1L);
        saved.setCreatedAt(LocalDateTime.now());
        saved.setUpdatedAt(LocalDateTime.now());

        when(noteRepository.save(any(Note.class))).thenReturn(saved);
        when(noteRepository.findByUserIdOrderByUpdatedAtDesc(10L)).thenReturn(List.of(saved));
        when(noteRepository.findByIdAndUserId(1L, 10L)).thenReturn(Optional.of(saved));

        Map<String, Object> created = notesTool.execute(Map.of(
                "operation", "CREATE",
                "title", "Ideas",
                "content", "Build AgentGPT"
        ));
        assertEquals("CREATE", created.get("operation"));
        assertEquals("Ideas", ((NoteResponse) created.get("note")).title());

        assertEquals(1, notesTool.execute(Map.of("operation", "LIST")).get("count"));
        assertEquals(1L, ((NoteResponse) notesTool.execute(Map.of("operation", "GET", "id", 1)).get("note")).id());

        notesTool.execute(Map.of("operation", "UPDATE", "id", 1, "title", "Updated Ideas"));
        assertEquals("Updated Ideas", saved.getTitle());

        notesTool.execute(Map.of("operation", "DELETE", "id", 1));
        verify(noteRepository).delete(saved);
    }

    @Test
    void preventsAccessingAnotherUsersNoteAndRejectsInvalidRequests() {
        when(noteRepository.findByIdAndUserId(99L, 10L)).thenReturn(Optional.empty());
        assertThrows(NoteNotFoundException.class, () -> notesTool.execute(Map.of("operation", "GET", "id", 99)));
        assertThrows(IllegalArgumentException.class, () -> noteService.createNote(new NoteRequest(" ", "content")));
        assertThrows(IllegalArgumentException.class, () -> notesTool.execute(Map.of("operation", "UPDATE", "id", 1)));
    }
}
