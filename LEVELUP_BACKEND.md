# LevelUP Backend Map

## Runtime

- Spring Boot entrypoint: `backend/src/main/java/com/ehtp/kanban_backend/Application.java`
- PostgreSQL config: `backend/src/main/resources/application.properties`
- Legacy cleanup script: `backend/src/main/resources/db/cleanup_legacy_tables.sql`

## Core Schema

- `users`: account identity, auth role, capacity, company profile field.
- `skills`: global supported skills, unique by `name`.
- `user_skills`: normalized user-to-skill join table with composite key `(user_id, skill_id)`.
- `projects`: project workspace metadata and `owner_id`.
- `project_members`: active project membership join table.
- `requirements`: backlog/user story parent records, with story points and priority.
- `subtasks`: requirement child tasks rendered on the kanban board.
- `sprints`: planned, active, and completed sprint lifecycle records.
- `task_status_history`, `sprint_metric_snapshot`, `ai_insights`, `decision_note`: audit, metrics, AI, and decision support tables.

Removed legacy tables from code and active database: `boards`, `project_memberships`.

## API Routes

- `GET /api/skills`: lists global skills from PostgreSQL.
- `PUT /api/users/profile`: updates current user name, email, company, and selected skill ids.
- `GET /api/projects/{id}/detail`: returns workspace detail, active sprint, tasks, and members.
- `POST /api/projects/{id}/requirements`: owner-only transactional requirement creation with inline subtasks.
- `POST /api/projects/{id}/sprints`: owner-only sprint initialization.
- `POST /api/projects/{id}/members`: owner-only invite by email.
- `GET /api/projects/{id}/metrics`: backend-calculated burndown, velocity, allocation, and health payload.
- `POST /api/projects/{id}/ai-insights`: owner-only n8n AI insight ingestion.
- `POST /api/projects/{id}/report`: owner-only automated project report webhook trigger.

## Authorization

Project-local roles are calculated from `projects.owner_id` and `project_members`.

- `OWNER`: current user owns the project.
- `MEMBER`: current user is invited through `project_members`.
- `VIEWER`: frontend fallback when no project access is established.

Owner-only mutations use `@PreAuthorize("@projectSecurity.hasRole(#id, 'OWNER')")` on nested project routes and `AuthorizationService.requireProjectOwner(...)` inside service methods.

## Frontend Architecture

- Global auth/profile state: `frontend/src/context/AuthContext.tsx`
- Project-local role hook: `frontend/src/context/ProjectContext.tsx`
- Sprint/project data store: `frontend/src/context/SprintContext.tsx`
- Header profile dropdown and skill combobox: `frontend/src/components/profile/ProfilePanel.tsx`
- Workspace and analytics UI: `frontend/src/pages/Dashboard.tsx`
- Kanban engine: `frontend/src/components/kanban/*`

## n8n Contracts

- Sprint metrics webhook property: `app.n8n.webhook-url`
- Automated report webhook property: `app.n8n.report-webhook-url`
- Report dispatch payload includes project identity, owner email, active sprint metadata, and backlog/subtask completion snapshot.
