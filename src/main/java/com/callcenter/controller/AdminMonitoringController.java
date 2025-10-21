package com.callcenter.controller;

import com.callcenter.dto.ActiveCallDTO;
import com.callcenter.dto.MonitoringEventDTO;
import com.callcenter.service.ActiveCallService;
import com.callcenter.service.FreeSwitchService;
import com.callcenter.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Controller for admin monitoring features
 * Allows admins to view active calls and intervene in 3 modes:
 * - SPY (Vigía): Listen only, cannot be heard
 * - WHISPER (Susurro): Speak to agent only, client cannot hear
 * - BARGE (Tripartita): Join as full participant, everyone hears
 */
@RestController
@RequestMapping("/api/admin/monitoring")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMonitoringController {

    private static final Logger logger = LoggerFactory.getLogger(AdminMonitoringController.class);

    @Autowired
    private ActiveCallService activeCallService;

    @Autowired
    private FreeSwitchService freeSwitchService;

    @Autowired
    private WebSocketService webSocketService;

    /**
     * Get all active calls for monitoring
     */
    @GetMapping("/active-calls")
    public ResponseEntity<List<ActiveCallDTO>> getActiveCalls() {
        logger.info("Admin requesting active calls list");
        List<ActiveCallDTO> activeCalls = activeCallService.getAllActiveCalls();
        return ResponseEntity.ok(activeCalls);
    }

    /**
     * Get a specific call details
     */
    @GetMapping("/active-calls/{callUuid}")
    public ResponseEntity<ActiveCallDTO> getCall(@PathVariable String callUuid) {
        logger.debug("Admin requesting call details: {}", callUuid);
        ActiveCallDTO call = activeCallService.getCall(callUuid);
        if (call == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(call);
    }

    /**
     * SPY MODE (Vigía) - Admin listens but cannot be heard
     */
    @PostMapping("/spy")
    public ResponseEntity<?> startSpyMode(@RequestBody Map<String, String> request) {
        String callUuid = request.get("callUuid");
        String adminExtension = request.get("adminExtension");
        String adminUsername = request.get("adminUsername");

        logger.info("Admin {} starting SPY mode on call: {}", adminUsername, callUuid);

        try {
            // Start spy monitoring via FreeSWITCH
            String adminCallUuid = freeSwitchService.spyCall(callUuid, adminExtension);

            // Update call tracking
            activeCallService.startMonitoring(callUuid, adminUsername, "SPY");

            // Notify via WebSocket
            MonitoringEventDTO event = MonitoringEventDTO.builder()
                    .eventType("MONITORING_STARTED")
                    .callUuid(callUuid)
                    .adminUsername(adminUsername)
                    .monitoringMode("SPY")
                    .timestamp(LocalDateTime.now())
                    .message("Admin started monitoring in SPY mode")
                    .build();

            webSocketService.sendToTopic("/topic/admin/monitoring", event);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "adminCallUuid", adminCallUuid,
                    "mode", "SPY",
                    "message", "Spy mode activated successfully"
            ));
        } catch (Exception e) {
            logger.error("Error starting spy mode", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /**
     * WHISPER MODE (Susurro) - Admin speaks to agent only
     */
    @PostMapping("/whisper")
    public ResponseEntity<?> startWhisperMode(@RequestBody Map<String, String> request) {
        String callUuid = request.get("callUuid");
        String adminExtension = request.get("adminExtension");
        String adminUsername = request.get("adminUsername");

        logger.info("Admin {} starting WHISPER mode on call: {}", adminUsername, callUuid);

        try {
            // Start whisper monitoring via FreeSWITCH
            String adminCallUuid = freeSwitchService.whisperCall(callUuid, adminExtension);

            // Update call tracking
            activeCallService.startMonitoring(callUuid, adminUsername, "WHISPER");

            // Notify via WebSocket
            MonitoringEventDTO event = MonitoringEventDTO.builder()
                    .eventType("MONITORING_STARTED")
                    .callUuid(callUuid)
                    .adminUsername(adminUsername)
                    .monitoringMode("WHISPER")
                    .timestamp(LocalDateTime.now())
                    .message("Admin started monitoring in WHISPER mode")
                    .build();

            webSocketService.sendToTopic("/topic/admin/monitoring", event);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "adminCallUuid", adminCallUuid,
                    "mode", "WHISPER",
                    "message", "Whisper mode activated successfully"
            ));
        } catch (Exception e) {
            logger.error("Error starting whisper mode", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /**
     * BARGE MODE (Tripartita) - Admin joins as full participant
     */
    @PostMapping("/barge")
    public ResponseEntity<?> startBargeMode(@RequestBody Map<String, String> request) {
        String callUuid = request.get("callUuid");
        String adminExtension = request.get("adminExtension");
        String adminUsername = request.get("adminUsername");

        logger.info("Admin {} starting BARGE mode on call: {}", adminUsername, callUuid);

        try {
            // Start barge monitoring via FreeSWITCH
            String adminCallUuid = freeSwitchService.bargeCall(callUuid, adminExtension);

            // Update call tracking
            activeCallService.startMonitoring(callUuid, adminUsername, "BARGE");

            // Notify via WebSocket
            MonitoringEventDTO event = MonitoringEventDTO.builder()
                    .eventType("MONITORING_STARTED")
                    .callUuid(callUuid)
                    .adminUsername(adminUsername)
                    .monitoringMode("BARGE")
                    .timestamp(LocalDateTime.now())
                    .message("Admin started monitoring in BARGE mode")
                    .build();

            webSocketService.sendToTopic("/topic/admin/monitoring", event);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "adminCallUuid", adminCallUuid,
                    "mode", "BARGE",
                    "message", "Barge mode activated successfully"
            ));
        } catch (Exception e) {
            logger.error("Error starting barge mode", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /**
     * Stop monitoring a call
     */
    @PostMapping("/stop")
    public ResponseEntity<?> stopMonitoring(@RequestBody Map<String, String> request) {
        String callUuid = request.get("callUuid");
        String adminCallUuid = request.get("adminCallUuid");
        String adminUsername = request.get("adminUsername");

        logger.info("Admin {} stopping monitoring on call: {}", adminUsername, callUuid);

        try {
            // Hangup admin's monitoring leg
            if (adminCallUuid != null && !adminCallUuid.isEmpty()) {
                freeSwitchService.hangupCall(adminCallUuid);
            }

            // Update call tracking
            activeCallService.stopMonitoring(callUuid);

            // Notify via WebSocket
            MonitoringEventDTO event = MonitoringEventDTO.builder()
                    .eventType("MONITORING_STOPPED")
                    .callUuid(callUuid)
                    .adminUsername(adminUsername)
                    .timestamp(LocalDateTime.now())
                    .message("Admin stopped monitoring")
                    .build();

            webSocketService.sendToTopic("/topic/admin/monitoring", event);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Monitoring stopped successfully"
            ));
        } catch (Exception e) {
            logger.error("Error stopping monitoring", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /**
     * Get active call count
     */
    @GetMapping("/stats/active-count")
    public ResponseEntity<Map<String, Integer>> getActiveCallCount() {
        int count = activeCallService.getActiveCallCount();
        return ResponseEntity.ok(Map.of("activeCallCount", count));
    }

    /**
     * Get FreeSWITCH status (for debugging)
     */
    @GetMapping("/freeswitch/status")
    public ResponseEntity<Map<String, Object>> getFreeSwitchStatus() {
        boolean connected = freeSwitchService.isConnected();
        String status = freeSwitchService.getStatus();
        return ResponseEntity.ok(Map.of(
                "connected", connected,
                "status", status
        ));
    }

    /**
     * Get active channels from FreeSWITCH (for debugging)
     */
    @GetMapping("/freeswitch/channels")
    public ResponseEntity<Map<String, Object>> getActiveChannels() {
        String channels = freeSwitchService.getActiveChannels();
        return ResponseEntity.ok(Map.of("channels", channels));
    }
}
