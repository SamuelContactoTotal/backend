package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActiveCallDTO {

    private String callUuid;
    private String agentExtension;
    private String agentName;
    private String clientNumber;
    private String callDirection; // INBOUND, OUTBOUND
    private String callState; // RINGING, ANSWERED, ACTIVE
    private LocalDateTime startTime;
    private Long duration; // Duration in seconds
    private Long campaignId;
    private String campaignName;

    // Monitoring info
    private boolean isBeingMonitored;
    private String monitoringMode; // SPY, WHISPER, BARGE
    private String monitoredBy; // Admin username
}
