package com.callcenter.service;

import com.callcenter.dto.ActiveCallDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service to manage active calls in memory for real-time monitoring
 */
@Service
public class ActiveCallService {

    private static final Logger logger = LoggerFactory.getLogger(ActiveCallService.class);

    // Thread-safe map to store active calls: UUID -> ActiveCallDTO
    private final Map<String, ActiveCallDTO> activeCalls = new ConcurrentHashMap<>();

    @Autowired
    private WebSocketService webSocketService;

    /**
     * Add a new active call to tracking
     */
    public void addCall(ActiveCallDTO call) {
        logger.info("Adding active call: {} (Agent: {}, Client: {})",
            call.getCallUuid(), call.getAgentExtension(), call.getClientNumber());
        activeCalls.put(call.getCallUuid(), call);

        // Notify admin dashboard via WebSocket
        webSocketService.sendToTopic("/topic/admin/calls", call);
    }

    /**
     * Update an existing call's information
     */
    public void updateCall(String callUuid, ActiveCallDTO updatedCall) {
        if (activeCalls.containsKey(callUuid)) {
            logger.info("Updating call: {}", callUuid);
            activeCalls.put(callUuid, updatedCall);

            // Notify admin dashboard via WebSocket
            webSocketService.sendToTopic("/topic/admin/calls", updatedCall);
        } else {
            logger.warn("Attempted to update non-existent call: {}", callUuid);
        }
    }

    /**
     * Update call state
     */
    public void updateCallState(String callUuid, String newState) {
        ActiveCallDTO call = activeCalls.get(callUuid);
        if (call != null) {
            logger.info("Updating call {} state to: {}", callUuid, newState);
            call.setCallState(newState);
            call.setDuration(ChronoUnit.SECONDS.between(call.getStartTime(), LocalDateTime.now()));

            // Notify admin dashboard
            webSocketService.sendToTopic("/topic/admin/calls", call);
        }
    }

    /**
     * Remove a call when it ends
     */
    public void removeCall(String callUuid) {
        ActiveCallDTO removedCall = activeCalls.remove(callUuid);
        if (removedCall != null) {
            logger.info("Removed ended call: {} (Agent: {})", callUuid, removedCall.getAgentExtension());

            // Notify admin that call ended
            removedCall.setCallState("ENDED");
            webSocketService.sendToTopic("/topic/admin/calls", removedCall);
        }
    }

    /**
     * Get all active calls
     */
    public List<ActiveCallDTO> getAllActiveCalls() {
        // Update durations before returning
        return activeCalls.values().stream()
            .peek(call -> {
                if (call.getStartTime() != null) {
                    call.setDuration(ChronoUnit.SECONDS.between(call.getStartTime(), LocalDateTime.now()));
                }
            })
            .collect(Collectors.toList());
    }

    /**
     * Get a specific call by UUID
     */
    public ActiveCallDTO getCall(String callUuid) {
        ActiveCallDTO call = activeCalls.get(callUuid);
        if (call != null && call.getStartTime() != null) {
            call.setDuration(ChronoUnit.SECONDS.between(call.getStartTime(), LocalDateTime.now()));
        }
        return call;
    }

    /**
     * Get calls for a specific agent
     */
    public List<ActiveCallDTO> getCallsByAgent(String agentExtension) {
        return activeCalls.values().stream()
            .filter(call -> call.getAgentExtension().equals(agentExtension))
            .peek(call -> {
                if (call.getStartTime() != null) {
                    call.setDuration(ChronoUnit.SECONDS.between(call.getStartTime(), LocalDateTime.now()));
                }
            })
            .collect(Collectors.toList());
    }

    /**
     * Mark a call as being monitored
     */
    public void startMonitoring(String callUuid, String adminUsername, String monitoringMode) {
        ActiveCallDTO call = activeCalls.get(callUuid);
        if (call != null) {
            logger.info("Admin {} started monitoring call {} in mode: {}", adminUsername, callUuid, monitoringMode);
            call.setBeingMonitored(true);
            call.setMonitoringMode(monitoringMode);
            call.setMonitoredBy(adminUsername);

            // Notify admin dashboard
            webSocketService.sendToTopic("/topic/admin/calls", call);
        }
    }

    /**
     * Stop monitoring a call
     */
    public void stopMonitoring(String callUuid) {
        ActiveCallDTO call = activeCalls.get(callUuid);
        if (call != null) {
            logger.info("Stopped monitoring call: {}", callUuid);
            call.setBeingMonitored(false);
            call.setMonitoringMode(null);
            call.setMonitoredBy(null);

            // Notify admin dashboard
            webSocketService.sendToTopic("/topic/admin/calls", call);
        }
    }

    /**
     * Get count of active calls
     */
    public int getActiveCallCount() {
        return activeCalls.size();
    }

    /**
     * Clear all calls (useful for testing or restart)
     */
    public void clearAllCalls() {
        logger.warn("Clearing all active calls from memory");
        activeCalls.clear();
    }
}
