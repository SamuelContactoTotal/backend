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
public class CallResponse {

    private Long id;
    private String callId;
    private String status;
    private String phoneNumber;
    private Long agentId;
    private Long contactId;
    private Long campaignId;
    private LocalDateTime startTime;
    private String message;
    private String sipCallId;
}
