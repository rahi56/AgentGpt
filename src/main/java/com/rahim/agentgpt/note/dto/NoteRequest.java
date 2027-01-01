package com.rahim.agentgpt.note.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "Note title is required")
        @Size(max = 200, message = "Note title must not exceed 200 characters")
        String title,

        @NotBlank(message = "Note content is required")
        @Size(max = 10000, message = "Note content must not exceed 10000 characters")
        String content
) {
}
