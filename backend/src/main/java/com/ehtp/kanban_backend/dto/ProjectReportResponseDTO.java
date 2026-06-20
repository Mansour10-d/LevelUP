package com.ehtp.kanban_backend.dto;

public record ProjectReportResponseDTO(
        Long projectId,
        String status,
        String message
) {}
