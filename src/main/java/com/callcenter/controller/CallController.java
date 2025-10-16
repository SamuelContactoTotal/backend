package com.callcenter.controller;

import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.model.Call;
import com.callcenter.service.CallService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private static final Logger logger = LoggerFactory.getLogger(CallController.class);

    @Autowired
    private CallService callService;

    @PostMapping("/make")
    public ResponseEntity<CallResponse> makeCall(@Valid @RequestBody CallRequest request) {
        logger.info("Making call request: Agent {} -> Phone {}", request.getAgentId(), request.getPhoneNumber());
        CallResponse response = callService.makeCall(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{callId}/hangup")
    public ResponseEntity<?> hangupCall(@PathVariable String callId) {
        logger.info("Hangup call request: {}", callId);
        callService.hangupCall(callId);
        return ResponseEntity.ok().body("Call hung up successfully");
    }

    @PostMapping("/{callId}/transfer")
    public ResponseEntity<?> transferCall(
            @PathVariable String callId,
            @RequestBody Map<String, String> request) {
        String destinationExtension = request.get("destination");
        logger.info("Transfer call request: {} -> {}", callId, destinationExtension);
        callService.transferCall(callId, destinationExtension);
        return ResponseEntity.ok().body("Call transferred successfully");
    }

    @PostMapping("/{callId}/complete")
    public ResponseEntity<?> completeCall(
            @PathVariable String callId,
            @RequestBody Map<String, Object> request) {
        String disposition = (String) request.get("disposition");
        String notes = (String) request.get("notes");
        String scheduleCallbackStr = (String) request.get("scheduleCallback");

        LocalDateTime scheduleCallback = null;
        if (scheduleCallbackStr != null && !scheduleCallbackStr.isEmpty()) {
            scheduleCallback = LocalDateTime.parse(scheduleCallbackStr);
        }

        logger.info("Complete call request: {} with disposition: {}", callId, disposition);
        callService.completeCall(callId, disposition, notes, scheduleCallback);
        return ResponseEntity.ok().body("Call completed successfully");
    }

    @GetMapping("/history")
    public ResponseEntity<List<Call>> getCallHistory(Pageable pageable) {
        logger.debug("Getting call history");
        List<Call> calls = callService.getCallHistory(pageable);
        return ResponseEntity.ok(calls);
    }

    @GetMapping("/{callId}")
    public ResponseEntity<Call> getCallById(@PathVariable String callId) {
        logger.debug("Getting call by id: {}", callId);
        Call call = callService.getCallByCallId(callId);
        return ResponseEntity.ok(call);
    }

    @GetMapping("/agent/{agentId}")
    public ResponseEntity<List<Call>> getCallsByAgent(@PathVariable Long agentId) {
        logger.debug("Getting calls for agent: {}", agentId);
        List<Call> calls = callService.getCallsByAgent(agentId);
        return ResponseEntity.ok(calls);
    }

    @GetMapping("/agent/{agentId}/recent")
    public ResponseEntity<List<Call>> getRecentCallsByAgent(
            @PathVariable Long agentId,
            @RequestParam(defaultValue = "10") int limit) {
        logger.debug("Getting recent calls for agent: {}, limit: {}", agentId, limit);
        List<Call> calls = callService.getRecentCallsByAgent(agentId, limit);
        return ResponseEntity.ok(calls);
    }

    @GetMapping("/campaign/{campaignId}")
    public ResponseEntity<List<Call>> getCallsByCampaign(@PathVariable Long campaignId) {
        logger.debug("Getting calls for campaign: {}", campaignId);
        List<Call> calls = callService.getCallsByCampaign(campaignId);
        return ResponseEntity.ok(calls);
    }

    @GetMapping("/range")
    public ResponseEntity<List<Call>> getCallsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        logger.debug("Getting calls from {} to {}", startDate, endDate);
        List<Call> calls = callService.getCallsByDateRange(startDate, endDate);
        return ResponseEntity.ok(calls);
    }
}
