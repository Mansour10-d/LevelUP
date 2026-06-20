package com.ehtp.kanban_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "requirements")
@Data
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Requirement extends BaseAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "story_points")
    private Integer storyPoints = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Task.Priority priority = Task.Priority.MEDIUM;

    @Column(length = 20)
    private String color; // Keep for UI compatibility

    @JsonIgnoreProperties({"tasks", "ownedProjects", "memberProjects", "passwordHash"})
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_user_id")
    private User assignee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequirementStatus status = RequirementStatus.BACKLOG;

    public enum RequirementStatus {
        BACKLOG, TODO, IN_PROGRESS, DONE
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnoreProperties({"requirements", "sprints", "members", "owner"})
    private Projet project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id", nullable = true)
    @JsonIgnoreProperties({"requirements", "project", "tasks"})
    private Sprint sprint;

    @OneToMany(mappedBy = "requirement", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnoreProperties("requirement")
    private List<Task> subtasks = new ArrayList<>();

    public Requirement() {}
}
