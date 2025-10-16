package com.callcenter.controller;

import com.callcenter.dto.StatisticsDTO;
import com.callcenter.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    @Autowired
    private ReportService reportService;

    @GetMapping("/dashboard")
    public ResponseEntity<StatisticsDTO> getDashboardStatistics() {
        logger.debug("Getting dashboard statistics");
        StatisticsDTO statistics = reportService.getDashboardStatistics();
        return ResponseEntity.ok(statistics);
    }

    @GetMapping("/calls-by-hour")
    public ResponseEntity<Map<String, Long>> getCallsByHour(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long campaignId) {
        LocalDate targetDate = date != null ? date : LocalDate.now();

        logger.debug("Getting calls by hour for date: {} and campaign: {}", targetDate, campaignId);

        Map<String, Long> callsByHour;
        if (campaignId != null) {
            callsByHour = reportService.getCallsByHourForCampaign(campaignId, targetDate);
        } else {
            callsByHour = reportService.getCallsByHour(targetDate);
        }

        return ResponseEntity.ok(callsByHour);
    }

    @GetMapping("/calls-by-disposition")
    public ResponseEntity<Map<String, Long>> getCallsByDisposition() {
        logger.debug("Getting calls by disposition");
        Map<String, Long> callsByDisposition = reportService.getCallsByDisposition();
        return ResponseEntity.ok(callsByDisposition);
    }

    @GetMapping("/agent-performance")
    public ResponseEntity<Map<String, Object>> getAgentPerformance(
            @RequestParam Long agentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
        logger.debug("Getting agent performance for agent: {} from {} to {}", agentId, dateFrom, dateTo);
        Map<String, Object> performance = reportService.getAgentPerformance(agentId, dateFrom, dateTo);
        return ResponseEntity.ok(performance);
    }

    @GetMapping("/agent-performance-list")
    public ResponseEntity<List<Map<String, Object>>> getAgentPerformanceList(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo) {
        logger.debug("Getting agent performance list from {} to {}", dateFrom, dateTo);
        List<Map<String, Object>> performanceList = reportService.getAgentPerformanceList(dateFrom, dateTo);
        return ResponseEntity.ok(performanceList);
    }

    @GetMapping("/campaign-stats/{campaignId}")
    public ResponseEntity<Map<String, Object>> getCampaignStatistics(@PathVariable Long campaignId) {
        logger.debug("Getting campaign statistics for campaign: {}", campaignId);
        Map<String, Object> stats = reportService.getCampaignStatistics(campaignId);
        return ResponseEntity.ok(stats);
    }
}
