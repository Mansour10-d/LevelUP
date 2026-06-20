package com.ehtp.kanban_backend.dto;

import lombok.Data;
import java.util.List;

@Data
public class N8nSprintMetricsDTO {
    private String projectId;
    private String projectName;
    private String ownerEmail;
    private SprintMeta sprintMeta;
    private List<BacklogSnapshotItem> activeBacklogSnapshot;

    @Data
    public static class SprintMeta {
        private String sprintId;
        private String objective;
        private Integer plannedPoints;
        private Long daysRemaining;
    }

    @Data
    public static class BacklogSnapshotItem {
        private String issueId;
        private String title;
        private String status;
        private Integer points;
        private Integer totalSubtasks;
        private Long completedSubtasks;
    }
}
