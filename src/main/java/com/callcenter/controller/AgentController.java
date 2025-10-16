package com.callcenter.controller;

import com.callcenter.model.AgentStatus;
import com.callcenter.model.User;
import com.callcenter.service.AgentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private static final Logger logger = LoggerFactory.getLogger(AgentController.class);

    @Autowired
    private AgentService agentService;

    @GetMapping
    public ResponseEntity<List<User>> getAllAgents() {
        logger.debug("Getting all agents");
        List<User> agents = agentService.getAllAgents();
        return ResponseEntity.ok(agents);
    }

    @GetMapping("/active")
    public ResponseEntity<List<User>> getActiveAgents() {
        logger.debug("Getting active agents");
        List<User> agents = agentService.getActiveAgents();
        return ResponseEntity.ok(agents);
    }

    @GetMapping("/available")
    public ResponseEntity<List<User>> getAvailableAgents() {
        logger.debug("Getting available agents");
        List<User> agents = agentService.getAvailableAgents();
        return ResponseEntity.ok(agents);
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getAgentById(@PathVariable Long id) {
        logger.debug("Getting agent by id: {}", id);
        User agent = agentService.getAgentById(id);
        return ResponseEntity.ok(agent);
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<AgentStatus> getAgentStatus(@PathVariable Long id) {
        logger.debug("Getting status for agent: {}", id);
        AgentStatus status = agentService.getCurrentStatus(id);
        if (status != null) {
            return ResponseEntity.ok(status);
        } else {
            return ResponseEntity.ok(new AgentStatus()); // Return empty status if none found
        }
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<AgentStatus> updateAgentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        String statusStr = (String) request.get("status");
        AgentStatus.Status status = AgentStatus.Status.valueOf(statusStr);
        Long campaignId = request.get("campaignId") != null ?
                Long.parseLong(request.get("campaignId").toString()) : null;
        String reason = (String) request.get("reason");

        logger.info("Updating agent {} status to: {}", id, status);
        AgentStatus agentStatus = agentService.updateAgentStatus(id, status, campaignId, reason);
        return ResponseEntity.ok(agentStatus);
    }

    @GetMapping("/{id}/status/history")
    public ResponseEntity<List<AgentStatus>> getAgentStatusHistory(@PathVariable Long id) {
        logger.debug("Getting status history for agent: {}", id);
        List<AgentStatus> history = agentService.getAgentStatusHistory(id);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/{id}/status/range")
    public ResponseEntity<List<AgentStatus>> getAgentStatusByDateRange(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        logger.debug("Getting agent {} status from {} to {}", id, startDate, endDate);
        List<AgentStatus> statuses = agentService.getAgentStatusByDateRange(id, startDate, endDate);
        return ResponseEntity.ok(statuses);
    }

    @GetMapping("/count/available")
    public ResponseEntity<Map<String, Long>> countAvailableAgents() {
        logger.debug("Counting available agents");
        long count = agentService.countAvailableAgents();
        return ResponseEntity.ok(Map.of("count", count));
    }

    @GetMapping("/count/busy")
    public ResponseEntity<Map<String, Long>> countBusyAgents() {
        logger.debug("Counting busy agents");
        long count = agentService.countBusyAgents();
        return ResponseEntity.ok(Map.of("count", count));
    }
}
