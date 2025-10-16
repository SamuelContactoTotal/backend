package com.callcenter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatisticsDTO {

    private Long totalCalls;
    private Long callsToday;
    private Long answeredCalls;
    private Long failedCalls;
    private Long abandonedCalls;
    private Long availableAgents;
    private Long busyAgents;
    private Long activeCampaigns;
    private Double averageDuration;
    private Double averageTalkDuration;
    private Double contactRate;
    private Double abandonmentRate;

    // Calls by hour (for charts)
    private Map<String, Long> callsByHour;

    // Calls by disposition
    private Map<String, Long> callsByDisposition;

    // Agent performance
    private Map<String, Object> agentPerformance;

    // Campaign statistics
    private Map<String, Object> campaignStats;
}
