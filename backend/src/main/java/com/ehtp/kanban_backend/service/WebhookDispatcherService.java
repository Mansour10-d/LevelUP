package com.ehtp.kanban_backend.service;

import com.ehtp.kanban_backend.dto.AiCallbackRequestDTO;
import com.ehtp.kanban_backend.dto.HealthDTO;
import com.ehtp.kanban_backend.dto.N8nDispatchResponseDTO;
import com.ehtp.kanban_backend.dto.N8nSprintMetricsDTO;
import com.ehtp.kanban_backend.model.Projet;
import com.ehtp.kanban_backend.model.Requirement;
import com.ehtp.kanban_backend.model.Sprint;
import com.ehtp.kanban_backend.model.Task;
import com.ehtp.kanban_backend.repository.RequirementRepository;
import com.ehtp.kanban_backend.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class WebhookDispatcherService {
    private static final Logger log = LoggerFactory.getLogger(WebhookDispatcherService.class);

    private final MetricsService metricsService;
    private final AiInsightService aiInsightService;
    private final RequirementRepository requirementRepository;
    private final TaskRepository taskRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.n8n.webhook-url:http://localhost:5678/webhook/levelup-sprint-ai-risk-engine}")
    private String webhookUrl;

    @Value("${app.n8n.report-webhook-url:http://localhost:5678/webhook/levelup-project-report-engine}")
    private String reportWebhookUrl;

    public WebhookDispatcherService(
            MetricsService metricsService, 
            AiInsightService aiInsightService,
            RequirementRepository requirementRepository,
            TaskRepository taskRepository
    ) {
        this.metricsService = metricsService;
        this.aiInsightService = aiInsightService;
        this.requirementRepository = requirementRepository;
        this.taskRepository = taskRepository;
    }

    @Async
    public void dispatchSprintMetrics(Sprint sprint) {
        dispatchSprintMetricsNow(sprint);
    }

    public N8nDispatchResponseDTO dispatchSprintMetricsNow(Sprint sprint) {
        Long sprintId = sprint.getSprintId();
        Long projectId = sprint.getProject() == null ? null : sprint.getProject().getId();
        HealthDTO health = null;
        try {
            health = metricsService.getHealth(sprintId);
            N8nSprintMetricsDTO payload = buildSprintRiskPayload(sprint);

            if (webhookUrl == null || webhookUrl.isBlank()) {
                log.warn("n8n Webhook URL is not configured. Skipping dispatch.");
                throw new IllegalStateException("Webhook URL not configured");
            }

            log.info("Dispatching sprint metrics to n8n webhook: {}", webhookUrl);
            restTemplate.postForObject(webhookUrl, payload, String.class);
            log.info("Successfully dispatched sprint metrics to n8n webhook");
            return new N8nDispatchResponseDTO(
                    projectId,
                    sprintId,
                    true,
                    true,
                    false,
                    webhookUrl,
                    "Successfully dispatched sprint metrics to n8n webhook"
            );
        } catch (Exception e) {
            log.error("Failed to dispatch metrics to n8n webhook", e);
            boolean fallbackUsed = false;
            try {
                if (health == null) {
                    health = new HealthDTO(80, "Good", new com.ehtp.kanban_backend.dto.HealthComponentDTO(1.0, 1.0, 1.0), "No bottlenecks detected");
                }
                log.info("Saving fallback AI insights because n8n dispatch failed");
                AiCallbackRequestDTO fallbackDto = new AiCallbackRequestDTO();
                fallbackDto.setSprintId(sprintId);

                if (health.score() < 50) {
                    fallbackDto.setPredictiveRisk("High risk. Sprint objective is at risk due to severe bottlenecks and workload imbalance.");
                    fallbackDto.setReassignmentSuggestions("Transfer tasks from overloaded members to team members with spare capacity.");
                    fallbackDto.setHistoricalPatterns("High cycle times observed on tasks in IN_PROGRESS status.");
                } else if (health.score() < 80) {
                    fallbackDto.setPredictiveRisk("Moderate risk. Minor delays detected in task transitions; the sprint is mostly on track.");
                    fallbackDto.setReassignmentSuggestions("Reassign 1-2 medium priority tasks to balance workload.");
                    fallbackDto.setHistoricalPatterns("Minor bottlenecks during status transitions.");
                } else {
                    fallbackDto.setPredictiveRisk("Low risk. Sprint objective is fully on track to be completed.");
                    fallbackDto.setReassignmentSuggestions("No task reassignments needed. Workload is well balanced.");
                    fallbackDto.setHistoricalPatterns("Stable velocity and capacity matching.");
                }

                aiInsightService.processCallback(fallbackDto);
                fallbackUsed = true;
                log.info("Saved local fallback AI insights successfully.");
            } catch (Exception ex) {
                log.error("Failed to save fallback AI insights", ex);
            }
            return new N8nDispatchResponseDTO(
                    projectId,
                    sprintId,
                    true,
                    false,
                    fallbackUsed,
                    webhookUrl,
                    fallbackUsed
                            ? "n8n dispatch failed; fallback local AI insights were saved"
                            : "n8n dispatch failed; fallback local AI insights could not be saved"
            );
        }
    }

    private N8nSprintMetricsDTO buildSprintRiskPayload(Sprint sprint) {
        Projet project = sprint.getProject();

        N8nSprintMetricsDTO.SprintMeta sprintMeta = new N8nSprintMetricsDTO.SprintMeta();
        sprintMeta.setSprintId(String.valueOf(sprint.getSprintId()));
        sprintMeta.setObjective(sprint.getObjective());
        sprintMeta.setPlannedPoints(sprint.getPlannedPoints());
        sprintMeta.setDaysRemaining(Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), sprint.getEndDate())));

        List<N8nSprintMetricsDTO.BacklogSnapshotItem> backlogSnapshot = requirementRepository.findBySprintSprintId(sprint.getSprintId()).stream()
                .map(requirement -> {
                    List<Task> subtasks = taskRepository.findByRequirementId(requirement.getId());
                    N8nSprintMetricsDTO.BacklogSnapshotItem item = new N8nSprintMetricsDTO.BacklogSnapshotItem();
                    item.setIssueId("LUP-" + requirement.getId());
                    item.setTitle(requirement.getTitle());
                    item.setStatus(requirement.getStatus().name());
                    item.setPoints(resolveRequirementPoints(requirement, subtasks));
                    item.setTotalSubtasks(subtasks.size());
                    item.setCompletedSubtasks(subtasks.stream().filter(task -> Boolean.TRUE.equals(task.getIsCompleted())).count());
                    return item;
                })
                .toList();

        N8nSprintMetricsDTO payload = new N8nSprintMetricsDTO();
        payload.setProjectId(String.valueOf(project.getId()));
        payload.setProjectName(project.getName());
        payload.setOwnerEmail(project.getOwner() == null ? null : project.getOwner().getEmail());
        payload.setSprintMeta(sprintMeta);
        payload.setActiveBacklogSnapshot(backlogSnapshot);
        return payload;
    }

    private Integer resolveRequirementPoints(Requirement requirement, List<Task> subtasks) {
        if (requirement.getStoryPoints() != null && requirement.getStoryPoints() > 0) {
            return requirement.getStoryPoints();
        }
        return subtasks.stream()
                .map(Task::getEffortPoints)
                .mapToInt(points -> points == null ? 0 : points)
                .sum();
    }

    @Async
    public void dispatchProjectReport(Projet project, Sprint activeSprint, List<Requirement> requirements) {
        try {
            java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
            payload.put("projectId", project.getId());
            payload.put("projectName", project.getName());
            payload.put("ownerEmail", project.getOwner() == null ? null : project.getOwner().getEmail());

            java.util.Map<String, Object> sprintMeta = new java.util.LinkedHashMap<>();
            if (activeSprint != null) {
                sprintMeta.put("sprintId", activeSprint.getSprintId());
                sprintMeta.put("objective", activeSprint.getObjective());
                sprintMeta.put("plannedPoints", activeSprint.getPlannedPoints());
                sprintMeta.put("daysRemaining", Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), activeSprint.getEndDate())));
            }
            payload.put("sprintMeta", sprintMeta);

            List<java.util.Map<String, Object>> backlog = requirements.stream()
                    .map(requirement -> {
                        List<Task> subtasks = taskRepository.findByRequirementId(requirement.getId());
                        java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
                        item.put("issueId", "LUP-" + requirement.getId());
                        item.put("title", requirement.getTitle());
                        item.put("status", requirement.getStatus().name());
                        item.put("points", requirement.getStoryPoints());
                        item.put("totalSubtasks", subtasks.size());
                        item.put("completedSubtasks", subtasks.stream().filter(task -> Boolean.TRUE.equals(task.getIsCompleted())).count());
                        return item;
                    })
                    .toList();
            payload.put("activeBacklogSnapshot", backlog);

            log.info("Dispatching project report request to n8n webhook: {}", reportWebhookUrl);
            restTemplate.postForObject(reportWebhookUrl, payload, String.class);
        } catch (Exception e) {
            log.error("Failed to dispatch project report request to n8n", e);
        }
    }
}
