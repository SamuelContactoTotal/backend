package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentStatusDTO {

    private Long id;

    @NotNull(message = "Agent ID is required")
    private Long agentId;

    @NotBlank(message = "Status is required")
    private String status;

    private Long campaignId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String reason;

    // Additional fields for display
    private String agentName;
    private String agentEmail;
    private String campaignName;
    private Long duration; // Duration in seconds
}
