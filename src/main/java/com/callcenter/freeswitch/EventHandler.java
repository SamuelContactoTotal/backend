package com.callcenter.freeswitch;

import com.callcenter.model.Call;
import com.callcenter.repository.CallRepository;
import com.callcenter.service.WebSocketService;
import org.freeswitch.esl.client.transport.event.EslEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
    private WebSocketService webSocketService;

    public void handleChannelCreate(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String callerNumber = headers.get("Caller-Caller-ID-Number");
            String destinationNumber = headers.get("Caller-Destination-Number");

            logger.info("CHANNEL_CREATE - UUID: {}, From: {}, To: {}", uuid, callerNumber, destinationNumber);

            // Find call by UUID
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
        } catch (Exception e) {
            logger.error("Error handling CHANNEL_CREATE event", e);
        }
    }

    public void handleChannelAnswer(EslEvent event) {
        try {
            Map<String, String> headers = event.getEventHeaders();
            String uuid = headers.get("Unique-ID");
            String answerState = headers.get("Answer-State");

            logger.info("CHANNEL_ANSWER - UUID: {}, Answer-State: {}", uuid, answerState);

            // Find call by UUID
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                call.setStatus(Call.CallStatus.ANSWERED);
                call.setAnswerTime(LocalDateTime.now());
                callRepository.save(call);

                // Notify via WebSocket
                webSocketService.notifyCallEvent(call.getCallId(), "CALL_ANSWERED", call);

                // If this is a predictive dialer call, it will be handled by the dialer service
            } else {
                logger.debug("No call found for UUID: {}", uuid);
            }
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

            // Find call by UUID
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

            // Find call by UUID
            Optional<Call> callOpt = callRepository.findBySipCallId(uuid);
            if (callOpt.isEmpty()) {
                callOpt = callRepository.findBySipCallId(otherLegUuid);
            }

            if (callOpt.isPresent()) {
                Call call = callOpt.get();
                call.setStatus(Call.CallStatus.CONNECTED);
                callRepository.save(call);

                // Notify via WebSocket
                webSocketService.notifyCallEvent(call.getCallId(), "CALL_CONNECTED", call);

                // Notify agent
                if (call.getAgentId() != null) {
                    webSocketService.sendToUser(call.getAgentId(), "CALL_CONNECTED", call);
                }
            }
        } catch (Exception e) {
            logger.error("Error handling CHANNEL_BRIDGE event", e);
        }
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
