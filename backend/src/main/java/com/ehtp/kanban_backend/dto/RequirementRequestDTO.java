package com.ehtp.kanban_backend.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RequirementRequestDTO {
    private String title;
    private String description;
    private String color;
    private Long sprintId;
    private Integer storyPoints;
    private Long assigneeId;
    private com.ehtp.kanban_backend.model.Task.Priority priority;
    private List<TaskRequestDTO> subtasks = new ArrayList<>();
}
