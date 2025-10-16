package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CallRequest {

    @NotNull(message = "Agent ID is required")
    private Long agentId;

    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    private Long contactId;

    @NotNull(message = "Campaign ID is required")
    private Long campaignId;

    private String callerId;

    private boolean recordCall = true;
}
