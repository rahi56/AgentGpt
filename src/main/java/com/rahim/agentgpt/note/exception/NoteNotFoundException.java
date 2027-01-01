package com.rahim.agentgpt.note.exception;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;

public class NoteNotFoundException extends ResourceNotFoundException {

    public NoteNotFoundException(Long id) {
        super("Note not found with id: " + id);
    }
}
