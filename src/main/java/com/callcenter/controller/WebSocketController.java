package com.callcenter.controller;

import com.callcenter.model.User;
import com.callcenter.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
public class WebSocketController {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketController.class);

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UserRepository userRepository;

    @MessageMapping("/call.event")
    @SendTo("/topic/calls")
    public Map<String, Object> sendCallEvent(@Payload Map<String, Object> event) {
        logger.debug("Received call event: {}", event);
        return event;
    }

    @MessageMapping("/agent.status")
    @SendTo("/topic/agents")
    public Map<String, Object> sendAgentStatus(@Payload Map<String, Object> status) {
        logger.debug("Received agent status: {}", status);
        return status;
    }

    @MessageMapping("/campaign.update")
    @SendTo("/topic/campaigns")
    public Map<String, Object> sendCampaignUpdate(@Payload Map<String, Object> update) {
        logger.debug("Received campaign update: {}", update);
        return update;
    }

    @MessageMapping("/chat.message")
    @SendTo("/topic/messages")
    public Map<String, Object> sendMessage(
            @Payload Map<String, Object> message,
            SimpMessageHeaderAccessor headerAccessor) {
        logger.debug("Received message: {}", message);
        return message;
    }

    /**
     * Handle WebRTC signaling messages (offer, answer, ICE candidates)
     */
    @MessageMapping("/webrtc.signal")
    public void handleWebRTCSignal(
            @Payload Map<String, Object> signal,
            Principal principal) {

        logger.info("=== WebRTC Signal Received ===");
        logger.info("Signal payload: {}", signal);
        logger.info("Principal: {}", principal != null ? principal.getName() : "NULL");

        if (principal == null) {
            logger.error("Principal is null! Cannot process WebRTC signal");
            return;
        }

        String fromUsername = principal.getName();
        String toExtension = (String) signal.get("to");
        String signalType = (String) signal.get("type");

        logger.info("WebRTC signal from {}: {} -> {}", fromUsername, signalType, toExtension);

        try {
            // Get sender user info
            Optional<User> fromUserOpt = userRepository.findByUsername(fromUsername);
            if (!fromUserOpt.isPresent()) {
                logger.error("Sender user not found in DB: {}", fromUsername);
                return;
            }
            User fromUser = fromUserOpt.get();
            logger.info("Found sender: {} (ID: {}, Extension: {})", fromUser.getUsername(), fromUser.getId(), fromUser.getSipExtension());

            // Find target user by extension OR username
            Optional<User> toUserOpt = userRepository.findBySipExtension(toExtension);

            // If not found by extension, try by username
            if (!toUserOpt.isPresent()) {
                toUserOpt = userRepository.findByUsername(toExtension);
            }

            if (!toUserOpt.isPresent()) {
                logger.warn("Target user with extension/username {} not found", toExtension);
                // Send error back to caller
                Map<String, Object> errorMsg = new HashMap<>();
                errorMsg.put("type", "error");
                errorMsg.put("message", "User not found");
                messagingTemplate.convertAndSendToUser(
                    fromUser.getUsername(),
                    "/queue/webrtc",
                    errorMsg
                );
                return;
            }
            User toUser = toUserOpt.get();
            logger.info("Found target: {} (ID: {}, Extension: {})", toUser.getUsername(), toUser.getId(), toUser.getSipExtension());

            // Prepare message with sender info
            Map<String, Object> forwardedSignal = new HashMap<>(signal);
            forwardedSignal.put("from", fromUser.getSipExtension());
            forwardedSignal.put("fromUserId", fromUser.getId().toString());
            forwardedSignal.put("fromUsername", fromUser.getUsername());

            // Send to target user using username (not ID)
            logger.info("Sending to user {} at /user/{}/queue/webrtc", toUser.getUsername(), toUser.getUsername());
            messagingTemplate.convertAndSendToUser(
                toUser.getUsername(),
                "/queue/webrtc",
                forwardedSignal
            );

            logger.info("Successfully forwarded {} from {} to {}", signalType, fromUsername, toUser.getUsername());

        } catch (Exception e) {
            logger.error("Error handling WebRTC signal", e);
            e.printStackTrace();
        }
    }
}
