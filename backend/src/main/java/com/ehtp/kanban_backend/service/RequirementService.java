package com.ehtp.kanban_backend.service;

import com.ehtp.kanban_backend.dto.RequirementRequestDTO;
import com.ehtp.kanban_backend.dto.TaskRequestDTO;
import com.ehtp.kanban_backend.model.Projet;
import com.ehtp.kanban_backend.model.Requirement;
import com.ehtp.kanban_backend.model.Sprint;
import com.ehtp.kanban_backend.model.Task;
import com.ehtp.kanban_backend.model.User;
import com.ehtp.kanban_backend.repository.ProjetRepository;
import com.ehtp.kanban_backend.repository.RequirementRepository;
import com.ehtp.kanban_backend.repository.SprintRepository;
import com.ehtp.kanban_backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RequirementService {
    private final RequirementRepository requirementRepository;
    private final SprintRepository sprintRepository;
    private final ProjetRepository projetRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;

    public RequirementService(
            RequirementRepository requirementRepository,
            SprintRepository sprintRepository,
            ProjetRepository projetRepository,
            UserRepository userRepository,
            AuthorizationService authorizationService
    ) {
        this.requirementRepository = requirementRepository;
        this.sprintRepository = sprintRepository;
        this.projetRepository = projetRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
    }

    @Transactional
    public Requirement createRequirement(RequirementRequestDTO dto) {
        if (dto.getSprintId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sprintId is required for this creation endpoint");
        }

        Sprint sprint = sprintRepository.findById(dto.getSprintId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
        authorizationService.requireProjectOwner(sprint.getProject().getId());

        if (sprint.getIsActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot inject requirement directly into an active sprint.");
        }

        Requirement requirement = buildRequirement(dto);
        requirement.setSprint(sprint);
        requirement.setProject(sprint.getProject());
        requirement.setStatus(Requirement.RequirementStatus.BACKLOG);
        applyAssignee(requirement, dto);
        attachSubtasks(requirement, dto);
        return requirementRepository.save(requirement);
    }

    @Transactional
    public Requirement createRequirementForProject(Long projectId, RequirementRequestDTO dto) {
        Projet project = projetRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        authorizationService.requireProjectOwner(projectId);

        Requirement requirement = buildRequirement(dto);
        requirement.setProject(project);
        requirement.setStatus(Requirement.RequirementStatus.BACKLOG);
        applyAssignee(requirement, dto);
        attachSubtasks(requirement, dto);
        return requirementRepository.save(requirement);
    }

    public List<Requirement> getRequirementsByProject(Long projectId) {
        return requirementRepository.findByProjectId(projectId);
    }

    public List<Requirement> getRequirementsBySprint(Long sprintId) {
        return requirementRepository.findBySprintSprintId(sprintId);
    }

    public Requirement getRequirementById(Long id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
    }

    public Requirement updateRequirement(Long id, RequirementRequestDTO dto) {
        Requirement requirement = getRequirementById(id);
        authorizationService.requireProjectOwner(requirement.getProject().getId());

        if (dto.getTitle() != null) {
            requirement.setTitle(dto.getTitle().trim());
        }
        if (dto.getDescription() != null) {
            requirement.setDescription(dto.getDescription());
        }
        if (dto.getColor() != null) {
            requirement.setColor(dto.getColor());
        }
        if (dto.getStoryPoints() != null) {
            requirement.setStoryPoints(Math.max(0, dto.getStoryPoints()));
        }
        if (dto.getPriority() != null) {
            requirement.setPriority(dto.getPriority());
        }
        if (dto.getSprintId() != null) {
            Sprint sprint = sprintRepository.findById(dto.getSprintId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
            if (sprint.getIsActive() && (requirement.getSprint() == null || sprint.getSprintId() != requirement.getSprint().getSprintId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot inject requirement directly into an active sprint.");
            }
            requirement.setSprint(sprint);
        }
        if (dto.getAssigneeId() != null) {
            requirement.setAssignee(resolveAssignableUser(requirement.getProject(), dto.getAssigneeId()));
        }

        return requirementRepository.save(requirement);
    }

    public void deleteRequirement(Long id) {
        Requirement requirement = getRequirementById(id);
        authorizationService.requireProjectOwner(requirement.getProject().getId());
        requirementRepository.delete(requirement);
    }

    private Requirement buildRequirement(RequirementRequestDTO dto) {
        Requirement requirement = new Requirement();
        requirement.setTitle(dto.getTitle() == null || dto.getTitle().isBlank() ? "Untitled Requirement" : dto.getTitle().trim());
        requirement.setDescription(dto.getDescription() == null ? "" : dto.getDescription());
        requirement.setColor(dto.getColor() == null ? "#3b82f6" : dto.getColor());
        requirement.setStoryPoints(dto.getStoryPoints() == null ? 0 : Math.max(0, dto.getStoryPoints()));
        requirement.setPriority(dto.getPriority() == null ? Task.Priority.MEDIUM : dto.getPriority());
        return requirement;
    }

    private void applyAssignee(Requirement requirement, RequirementRequestDTO dto) {
        if (dto.getAssigneeId() == null) {
            return;
        }
        requirement.setAssignee(resolveAssignableUser(requirement.getProject(), dto.getAssigneeId()));
    }

    private void attachSubtasks(Requirement requirement, RequirementRequestDTO dto) {
        if (dto.getSubtasks() == null || dto.getSubtasks().isEmpty()) {
            return;
        }
        for (TaskRequestDTO subtaskDto : dto.getSubtasks()) {
            if (subtaskDto.getTitle() == null || subtaskDto.getTitle().isBlank()) {
                continue;
            }
            Task task = new Task();
            task.setTitle(subtaskDto.getTitle().trim());
            task.setDescription(subtaskDto.getDescription() == null ? "" : subtaskDto.getDescription());
            task.setPriority(subtaskDto.getPriority() == null ? requirement.getPriority() : subtaskDto.getPriority());
            task.setStatus(subtaskDto.getStatus() == null ? Task.TaskStatus.TODO : subtaskDto.getStatus());
            task.setEffortPoints(subtaskDto.getEffortPoints() == null ? 0 : Math.max(0, subtaskDto.getEffortPoints()));
            task.setEstimatedHours(subtaskDto.getEstimatedHours() == null ? 0 : Math.max(0, subtaskDto.getEstimatedHours()));
            task.setRequirement(requirement);
            task.setSprint(requirement.getSprint());
            task.setStatusChangedAt(LocalDateTime.now());

            if (subtaskDto.getAssigneeId() != null) {
                task.setAssignee(resolveAssignableUser(requirement.getProject(), subtaskDto.getAssigneeId()));
            } else if (requirement.getAssignee() != null) {
                task.setAssignee(requirement.getAssignee());
            }

            requirement.getSubtasks().add(task);
        }
    }

    private User resolveAssignableUser(Projet project, Long assigneeId) {
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        boolean isOwner = project.getOwner() != null && project.getOwner().getId() == assignee.getId();
        boolean isMember = project.getMembers() != null
                && project.getMembers().stream().anyMatch(member -> member.getId() == assignee.getId());
        if (!isOwner && !isMember) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignee is not a member of this project");
        }
        return assignee;
    }
}
