# Database Schema and Relationships

This document maps the current LevelUP PostgreSQL schema to the Spring Boot model layer.

## Current Tables

## `users`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/User.java`
- **Purpose**: Stores account identity, global auth role, capacity, company, and login credentials.
- **Relationships**: owns `projects`, belongs to projects through `project_members`, selects skills through `user_skills`, can be assigned to `subtasks`.

## `skills`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/Skill.java`
- **Purpose**: Definitive global skill catalog.
- **Constraints**: `name` is unique and indexed.

## `user_skills`
- **Model mapping**: `User.skills` / `Skill.users`
- **Purpose**: Normalized many-to-many user skill selections.
- **Key**: composite primary key `(user_id, skill_id)`.

## `projects`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/Projet.java`
- **Purpose**: Project workspace metadata and owner link.
- **Relationships**: owner is `users.id`; members through `project_members`; contains `requirements` and `sprints`.

## `project_members`
- **Model mapping**: `Projet.members`
- **Purpose**: Active project membership join table.
- **Role rule**: project-local role is derived dynamically. Owner comes from `projects.owner_id`; invited collaborators are `MEMBER`.

## `requirements`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/Requirement.java`
- **Purpose**: Backlog/user story parent records with `story_points`, `priority`, status, and optional sprint assignment.
- **Relationships**: belongs to `projects`, optionally belongs to `sprints`, contains `subtasks`.

## `subtasks`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/Task.java`
- **Purpose**: Child work items rendered in the kanban columns `TODO`, `IN_PROGRESS`, `DONE`.
- **Relationships**: belongs to `requirements`, optionally belongs to `sprints`, optionally assigned to `users`.

## `sprints`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/Sprint.java`
- **Purpose**: Sprint lifecycle, objective, dates, planned points, and active/concluded flags.
- **Relationships**: belongs to `projects`, owns sprint-scoped `requirements`, `subtasks`, and `ai_insights`.

## `task_status_history`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/TaskStatusHistory.java`
- **Purpose**: Status transition audit for subtasks.

## `decision_note`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/DecisionNote.java`
- **Purpose**: Decision log attached to subtasks.

## `ai_insights`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/AiInsight.java`
- **Purpose**: Stores n8n/AI risk results, bottleneck alerts, and standup summaries.

## `sprint_metric_snapshot`
- **Model**: `backend/src/main/java/com/ehtp/kanban_backend/model/SprintMetricSnapshot.java`
- **Purpose**: Stores velocity and health snapshots for historical analysis.

## Removed Legacy Tables

The following prototype tables were removed from JPA mappings and dropped from the active PostgreSQL database:

- `boards`
- `project_memberships`

Cleanup script: `backend/src/main/resources/db/cleanup_legacy_tables.sql`

## Entity Relationship Diagram

```mermaid
erDiagram
    users ||--o{ projects : "owns"
    users }o--o{ projects : "member via project_members"
    users }o--o{ skills : "selects via user_skills"
    users ||--o{ subtasks : "assigned to"
    users ||--o{ task_status_history : "changed by"
    users ||--o{ decision_note : "created by"

    projects ||--o{ requirements : "contains"
    projects ||--o{ sprints : "contains"

    sprints ||--o{ requirements : "scopes"
    sprints ||--o{ subtasks : "tracks"
    sprints ||--o{ ai_insights : "receives"

    requirements ||--o{ subtasks : "contains"
    subtasks ||--o{ decision_note : "has"
    subtasks ||--o{ task_status_history : "has"
```
