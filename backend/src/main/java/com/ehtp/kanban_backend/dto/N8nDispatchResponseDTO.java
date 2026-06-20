package com.ehtp.kanban_backend.dto;

public record N8nDispatchResponseDTO(
        Long projectId,
        Long sprintId,
        boolean attempted,
        boolean dispatched,
        boolean fallbackUsed,
        String webhookUrl,
        String message
) {}
