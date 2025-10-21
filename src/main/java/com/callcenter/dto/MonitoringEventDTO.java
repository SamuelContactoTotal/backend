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
public class MonitoringEventDTO {

    private String eventType; // CALL_STARTED, CALL_ANSWERED, CALL_ENDED, MONITORING_STARTED, MONITORING_STOPPED
    private String callUuid;
    private String agentExtension;
    private String agentName;
    private String clientNumber;
    private String adminUsername;
    private String monitoringMode; // SPY, WHISPER, BARGE
    private LocalDateTime timestamp;
    private String message;
}
