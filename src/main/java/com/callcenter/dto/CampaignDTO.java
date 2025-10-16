package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CampaignDTO {

    private Long id;

    @NotBlank(message = "Campaign name is required")
    private String name;

    private String description;

    @NotBlank(message = "Status is required")
    private String status;

    @NotBlank(message = "Dial mode is required")
    private String dialMode;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    @Min(value = 1, message = "Max attempts must be at least 1")
    private Integer maxAttempts = 3;

    @Min(value = 1, message = "Retry interval must be at least 1 minute")
    private Integer retryInterval = 60;

    private String callerId;

    @DecimalMin(value = "1.0", message = "Aggressiveness must be at least 1.0")
    @DecimalMax(value = "2.0", message = "Aggressiveness must be at most 2.0")
    private BigDecimal aggressiveness = BigDecimal.valueOf(1.20);

    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Statistics fields
    private Long totalContacts;
    private Long pendingContacts;
    private Long contactedContacts;
    private Long totalCalls;
    private Long answeredCalls;
    private Double contactRate;
}
