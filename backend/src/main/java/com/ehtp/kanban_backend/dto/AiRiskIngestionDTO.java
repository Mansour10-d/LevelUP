package com.ehtp.kanban_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.util.List;

@Data
public class AiRiskIngestionDTO {
    @NotNull
    @Min(0)
    @Max(100)
    private Integer sprintHealthScore;

    @NotBlank
    @Pattern(regexp = "LOW|MEDIUM|HIGH", message = "riskLevel must be LOW, MEDIUM, or HIGH")
    private String riskLevel;

    @Valid
    @NotNull
    private List<BottleneckAlert> bottleneckAlerts;

    @NotBlank
    private String automatedStandupSummary;

    @Data
    public static class BottleneckAlert {
        @NotBlank
        private String issueId;

        @NotBlank
        private String warningMessage;
    }
}
