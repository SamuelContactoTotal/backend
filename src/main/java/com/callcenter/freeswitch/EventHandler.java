package com.callcenter.freeswitch;

import com.callcenter.dto.ActiveCallDTO;
import com.callcenter.model.Call;
import com.callcenter.model.User;
import com.callcenter.repository.CallRepository;
import com.callcenter.repository.UserRepository;
import com.callcenter.service.ActiveCallService;
import com.callcenter.service.FreeSwitchService;
import com.callcenter.service.WebSocketService;
import org.freeswitch.esl.client.transport.event.EslEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Component
public class EventHandler {

    private static final Logger logger = LoggerFactory.getLogger(EventHandler.class);

    @Autowired
    private CallRepository callRepository;

    @Autowired
    private ActiveCallService activeCallService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WebSocketService webSocketService;

    @Autowired
    @Lazy
    private FreeSwitchService freeSwitchService;

    public void handleChannelCreate(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String callerNumber = headers.get("Caller-Caller-ID-Number");
            String destinationNumber = headers.get("Caller-Destination-Number");
            String direction = headers.get("Call-Direction");

            logger.info("CHANNEL_CREATE - UUID: {}, From: {}, To: {}, Direction: {}",
                uuid, callerNumber, destinationNumber, direction);

            // Find call by UUID in database
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                if (Call.CallStatus.INITIATED.equals(call.getStatus())) {
                    call.setStatus(Call.CallStatus.DIALING);
                    callRepository.save(call);

                    // Notify via WebSocket
                    webSocketService.notifyCallEvent(call.getCallId(), "CALL_DIALING", call);
                }
            }

            // Add to active calls for admin monitoring
            // Try to identify agent extension from caller or destination
            String agentExtension = identifyAgentExtension(callerNumber, destinationNumber);

            if (agentExtension != null) {
                // Get agent info
                Optional<User> agentOpt = userRepository.findBySipExtension(agentExtension);

                ActiveCallDTO activeCall = ActiveCallDTO.builder()
                    .callUuid(uuid)
                    .agentExtension(agentExtension)
                    .agentName(agentOpt.map(u -> u.getFirstName() + " " + u.getLastName()).orElse("Unknown"))
                    .clientNumber(agentExtension.equals(callerNumber) ? destinationNumber : callerNumber)
                    .callDirection("outbound".equalsIgnoreCase(direction) ? "OUTBOUND" : "INBOUND")
                    .callState("DIALING")
                    .startTime(LocalDateTime.now())
                    .duration(0L)
                    .isBeingMonitored(false)
                    .build();

                activeCallService.addCall(activeCall);
                logger.info("Added active call to monitoring: {}", uuid);
            }
        } catch (Exception e) {
            logger.error("Error handling CHANNEL_CREATE event", e);
        }
    }

    /**
     * Try to identify which party is the agent based on extension pattern
     */
    private String identifyAgentExtension(String callerNumber, String destinationNumber) {
        // Agent extensions are typically 4 digits (1001, 1002, etc.)
        if (isAgentExtension(callerNumber)) {
            return callerNumber;
        }
        if (isAgentExtension(destinationNumber)) {
            return destinationNumber;
        }
        return null;
    }

    private boolean isAgentExtension(String number) {
        // Check if number matches agent extension pattern (1001-1999)
        return number != null && number.matches("1[0-9]{3}");
    }

    public void handleChannelAnswer(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String answerState = headers.get("Answer-State");

            logger.info("CHANNEL_ANSWER - UUID: {}, Answer-State: {}", uuid, answerState);

            // Update database
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                call.setStatus(Call.CallStatus.ANSWERED);
                call.setAnswerTime(LocalDateTime.now());
                callRepository.save(call);

                // Notify via WebSocket
                webSocketService.notifyCallEvent(call.getCallId(), "CALL_ANSWERED", call);
            } else {
                logger.debug("No call found in database for UUID: {}", uuid);
            }

            // Update active call for admin monitoring
            activeCallService.updateCallState(uuid, "ANSWERED");
            logger.info("Updated active call state to ANSWERED: {}", uuid);

        } catch (Exception e) {
            logger.error("Error handling CHANNEL_ANSWER event", e);
        }
    }

    public void handleChannelHangup(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String hangupCause = headers.get("Hangup-Cause");
            String duration = headers.get("variable_duration");
            String billsec = headers.get("variable_billsec");

            logger.info("CHANNEL_HANGUP - UUID: {}, Cause: {}, Duration: {}, Billsec: {}",
                    uuid, hangupCause, duration, billsec);

            // Update database
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                call.setEndTime(LocalDateTime.now());
                call.setHangupCause(hangupCause);

                // Set status based on hangup cause
                if ("NORMAL_CLEARING".equals(hangupCause)) {
                    call.setStatus(Call.CallStatus.COMPLETED);
                } else if ("NO_ANSWER".equals(hangupCause)) {
                    call.setStatus(Call.CallStatus.FAILED);
                } else {
                    call.setStatus(Call.CallStatus.FAILED);
                }

                // Set duration
                if (duration != null) {
                    try {
                        call.setDuration(Integer.parseInt(duration));
                    } catch (NumberFormatException e) {
                        logger.warn("Invalid duration value: {}", duration);
                    }
                }

                // Set talk duration
                if (billsec != null) {
                    try {
                        call.setTalkDuration(Integer.parseInt(billsec));
                    } catch (NumberFormatException e) {
                        logger.warn("Invalid billsec value: {}", billsec);
                    }
                }

                callRepository.save(call);

                // Notify via WebSocket
                webSocketService.notifyCallEvent(call.getCallId(), "CALL_ENDED", call);

                // Notify agent if assigned
                if (call.getAgentId() != null) {
                    webSocketService.sendToUser(call.getAgentId(), "CALL_ENDED", call);
                }
            }

            // Remove from active calls for admin monitoring
            activeCallService.removeCall(uuid);
            logger.info("Removed active call from monitoring: {}", uuid);

        } catch (Exception e) {
            logger.error("Error handling CHANNEL_HANGUP event", e);
        }
    }

    public void handleChannelBridge(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String otherLegUuid = headers.get("Other-Leg-Unique-ID");

            logger.info("CHANNEL_BRIDGE - UUID: {}, Other-Leg-UUID: {}", uuid, otherLegUuid);

            // Start automatic recording for all calls
            String recordingPath = generateRecordingPath(uuid);
            try {
                freeSwitchService.startRecording(uuid, recordingPath);
                logger.info("Started automatic recording for UUID: {} at path: {}", uuid, recordingPath);
            } catch (Exception e) {
                logger.error("Failed to start recording for UUID: {}", uuid, e);
            }

            // Update database
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isEmpty()) {
                callOpt = callRepository.findBySipCallId(otherLegUuid);
            }

            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                call.setStatus(Call.CallStatus.CONNECTED);
                call.setRecordingPath(recordingPath);
                callRepository.save(call);

                // Notify via WebSocket
                webSocketService.notifyCallEvent(call.getCallId(), "CALL_CONNECTED", call);

                // Notify agent
                if (call.getAgentId() != null) {
                    webSocketService.sendToUser(call.getAgentId(), "CALL_CONNECTED", call);
                }
            }

            // Update active calls to ACTIVE state
            activeCallService.updateCallState(uuid, "ACTIVE");
            activeCallService.updateCallState(otherLegUuid, "ACTIVE");
            logger.info("Updated active calls to ACTIVE state");

        } catch (Exception e) {
            logger.error("Error handling CHANNEL_BRIDGE event", e);
        }
    }

    /**
     * Generate recording path for automatic recording
     */
    private String generateRecordingPath(String uuid) {
        LocalDateTime now = LocalDateTime.now();
        return String.format("/var/recordings/%d/%02d/%02d/%s.wav",
                now.getYear(),
                now.getMonthValue(),
                now.getDayOfMonth(),
                uuid);
    }

    public void handleChannelUnbridge(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");

            logger.info("CHANNEL_UNBRIDGE - UUID: {}", uuid);

            // Find call by UUID
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                // Don't change status here, wait for HANGUP event
                logger.debug("Call unbridged: {}", call.getCallId());
            }
        } catch (Exception e) {
            logger.error("Error handling CHANNEL_UNBRIDGE event", e);
        }
    }

    public void handleChannelRouting(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");

            logger.debug("CHANNEL_ROUTING - UUID: {}", uuid);

            // Find call by UUID
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                if (Call.CallStatus.DIALING.equals(call.getStatus())) {
                    call.setStatus(Call.CallStatus.RINGING);
                    callRepository.save(call);

                    // Notify via WebSocket
                    webSocketService.notifyCallEvent(call.getCallId(), "CALL_RINGING", call);
                }
            }
        } catch (Exception e) {
            logger.error("Error handling CHANNEL_ROUTING event", e);
        }
    }

    public void handleHeartbeat(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String sessionCount = headers.get("Session-Count");
            logger.trace("HEARTBEAT - Session-Count: {}", sessionCount);
        } catch (Exception e) {
            logger.error("Error handling HEARTBEAT event", e);
        }
    }
}
