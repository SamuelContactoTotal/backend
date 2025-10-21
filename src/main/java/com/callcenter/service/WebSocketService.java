package com.callcenter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class WebSocketService {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketService.class);

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Send message to a specific user
     */
    public void sendToUser(Long userId, String eventType, Object payload) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", eventType);
            message.put("payload", payload);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSendToUser(
                    userId.toString(),
                    "/queue/messages",
                    message
            );

            logger.debug("Sent message to user {}: {}", userId, eventType);
        } catch (Exception e) {
            logger.error("Error sending message to user {}", userId, e);
        }
    }

    /**
     * Broadcast message to all users
     */
    public void sendToAll(String destination, Object payload) {
        try {
            messagingTemplate.convertAndSend("/topic/" + destination, payload);
            logger.debug("Broadcast message to /topic/{}", destination);
        } catch (Exception e) {
            logger.error("Error broadcasting message", e);
        }
    }

    /**
     * Send call event notification
     */
    public void notifyCallEvent(String callId, String eventType, Object callData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("callId", callId);
            message.put("eventType", eventType);
            message.put("data", callData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/calls", message);
            logger.debug("Notified call event: {} for call: {}", eventType, callId);
        } catch (Exception e) {
            logger.error("Error notifying call event", e);
        }
    }

    /**
     * Send agent status change notification
     */
    public void notifyAgentStatus(Long agentId, String status, Object statusData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("agentId", agentId);
            message.put("status", status);
            message.put("data", statusData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/agents", message);
            logger.debug("Notified agent status change: {} for agent: {}", status, agentId);
        } catch (Exception e) {
            logger.error("Error notifying agent status", e);
        }
    }

    /**
     * Send campaign update notification
     */
    public void notifyCampaignUpdate(Long campaignId, String action, Object campaignData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("campaignId", campaignId);
            message.put("action", action);
            message.put("data", campaignData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/campaigns", message);
            logger.debug("Notified campaign update: {} for campaign: {}", action, campaignId);
        } catch (Exception e) {
            logger.error("Error notifying campaign update", e);
        }
    }

    /**
     * Send contact assignment notification to agent
     */
    public void notifyContactAssigned(Long agentId, Object contactData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "NEW_CONTACT_ASSIGNED");
            message.put("contact", contactData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSendToUser(
                    agentId.toString(),
                    "/queue/contacts",
                    message
            );

            logger.debug("Notified contact assignment to agent: {}", agentId);
        } catch (Exception e) {
            logger.error("Error notifying contact assignment", e);
        }
    }

    /**
     * Send real-time statistics update
     */
    public void notifyStatisticsUpdate(Object statistics) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "STATISTICS_UPDATE");
            message.put("data", statistics);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/statistics", message);
            logger.debug("Notified statistics update");
        } catch (Exception e) {
            logger.error("Error notifying statistics update", e);
        }
    }

    /**
     * Generic method to send to a topic
     * Used by other services like ActiveCallService
     */
    public void sendToTopic(String topic, Object payload) {
        try {
            messagingTemplate.convertAndSend(topic, payload);
            logger.debug("Sent message to topic: {}", topic);
        } catch (Exception e) {
            logger.error("Error sending message to topic: {}", topic, e);
        }
    }

    /**
     * Notify admin dashboard about active call update
     */
    public void notifyAdminCallUpdate(Object callData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "ACTIVE_CALL_UPDATE");
            message.put("data", callData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/admin/calls", message);
            logger.debug("Notified admin call update");
        } catch (Exception e) {
            logger.error("Error notifying admin call update", e);
        }
    }

    /**
     * Notify admin dashboard about monitoring event
     */
    public void notifyAdminMonitoringEvent(String eventType, Object eventData) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", eventType);
            message.put("data", eventData);
            message.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSend("/topic/admin/monitoring", message);
            logger.debug("Notified admin monitoring event: {}", eventType);
        } catch (Exception e) {
            logger.error("Error notifying admin monitoring event", e);
        }
    }
}
