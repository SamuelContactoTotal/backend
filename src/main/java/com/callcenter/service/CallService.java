package com.callcenter.service;

import com.callcenter.dto.CallRequest;
import com.callcenter.dto.CallResponse;
import com.callcenter.model.AgentStatus;
import com.callcenter.model.Call;
import com.callcenter.model.Contact;
import com.callcenter.repository.CallRepository;
import com.callcenter.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CallService {

    private static final Logger logger = LoggerFactory.getLogger(CallService.class);

    @Autowired
    private CallRepository callRepository;

    @Autowired
    private FreeSwitchService freeSwitchService;

    @Autowired
    private ContactService contactService;

    @Autowired
    private AgentService agentService;

    @Autowired
    private WebSocketService webSocketService;

    @Transactional
    public CallResponse makeCall(CallRequest request) {
        logger.info("Making call: Agent {} -> Phone {}", request.getAgentId(), request.getPhoneNumber());

        try {
            // Create call record
            Call call = new Call();
            call.setCallId(UUID.randomUUID().toString());
            call.setAgentId(request.getAgentId());
            call.setContactId(request.getContactId());
            call.setCampaignId(request.getCampaignId());
            call.setPhoneNumber(request.getPhoneNumber());
            call.setStatus(Call.CallStatus.INITIATED);
            call.setStartTime(LocalDateTime.now());

            Call savedCall = callRepository.save(call);

            // Get agent extension
            String agentExtension = agentService.getAgentExtension(request.getAgentId());

            // Build variables
            Map<String, String> variables = new HashMap<>();
            variables.put("call_id", savedCall.getCallId());
            variables.put("campaign_id", request.getCampaignId().toString());
            if (request.getContactId() != null) {
                variables.put("contact_id", request.getContactId().toString());
            }

            // Determine caller ID
            String callerId = request.getCallerId() != null ? request.getCallerId() : "Unknown";

            // Originate call via FreeSWITCH
            String sipCallId = freeSwitchService.originateCall(
                    agentExtension,
                    request.getPhoneNumber(),
                    callerId,
                    variables
            );

            // Update call with SIP call ID
            savedCall.setSipCallId(sipCallId);
            savedCall.setStatus(Call.CallStatus.DIALING);
            savedCall = callRepository.save(savedCall);

            // Start recording if requested
            if (request.isRecordCall()) {
                String recordingPath = generateRecordingPath(savedCall);
                savedCall.setRecordingPath(recordingPath);
                callRepository.save(savedCall);
                freeSwitchService.startRecording(sipCallId, recordingPath);
            }

            // Update agent status to BUSY
            agentService.updateAgentStatus(request.getAgentId(), AgentStatus.Status.BUSY, request.getCampaignId(), null);

            // Update contact attempts
            if (request.getContactId() != null) {
                contactService.incrementContactAttempts(request.getContactId());
            }

            // Notify via WebSocket
            webSocketService.notifyCallEvent(savedCall.getCallId(), "CALL_INITIATED", savedCall);
            webSocketService.sendToUser(request.getAgentId(), "CALL_INITIATED", savedCall);

            return CallResponse.builder()
                    .id(savedCall.getId())
                    .callId(savedCall.getCallId())
                    .status(savedCall.getStatus().name())
                    .phoneNumber(savedCall.getPhoneNumber())
                    .agentId(savedCall.getAgentId())
                    .contactId(savedCall.getContactId())
                    .campaignId(savedCall.getCampaignId())
                    .startTime(savedCall.getStartTime())
                    .sipCallId(sipCallId)
                    .message("Call initiated successfully")
                    .build();

        } catch (Exception e) {
            logger.error("Error making call", e);
            throw new RuntimeException("Failed to make call: " + e.getMessage());
        }
    }

    @Transactional
    public void hangupCall(String callId) {
        logger.info("Hanging up call: {}", callId);

        Call call = callRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));

        if (call.getSipCallId() != null) {
            freeSwitchService.hangupCall(call.getSipCallId());
        }

        call.setStatus(Call.CallStatus.COMPLETED);
        call.setEndTime(LocalDateTime.now());
        calculateDuration(call);
        callRepository.save(call);

        // Update agent status to AVAILABLE
        if (call.getAgentId() != null) {
            agentService.updateAgentStatus(call.getAgentId(), AgentStatus.Status.AFTER_CALL_WORK, call.getCampaignId(), null);
        }

        webSocketService.notifyCallEvent(callId, "CALL_ENDED", call);
    }

    @Transactional
    public void transferCall(String callId, String destinationExtension) {
        logger.info("Transferring call: {} to {}", callId, destinationExtension);

        Call call = callRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));

        if (call.getSipCallId() != null) {
            freeSwitchService.transferCall(call.getSipCallId(), destinationExtension);
        }

        webSocketService.notifyCallEvent(callId, "CALL_TRANSFERRED", call);
    }

    @Transactional
    public void completeCall(String callId, String disposition, String notes, LocalDateTime scheduleCallback) {
        logger.info("Completing call: {} with disposition: {}", callId, disposition);

        Call call = callRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));

        call.setDisposition(disposition);
        call.setNotes(notes);
        callRepository.save(call);

        // Update contact status
        if (call.getContactId() != null) {
            Contact.ContactStatus contactStatus = mapDispositionToContactStatus(disposition);
            contactService.updateContactStatus(call.getContactId(), contactStatus, notes);

            // Schedule callback if requested
            if (scheduleCallback != null) {
                Contact contact = contactService.getContactById(call.getContactId());
                contact.setScheduleCallback(scheduleCallback);
                contactService.updateContact(contact.getId(), contact);
            }
        }

        // Update agent status to AVAILABLE
        if (call.getAgentId() != null) {
            agentService.updateAgentStatus(call.getAgentId(), AgentStatus.Status.AVAILABLE, call.getCampaignId(), null);
        }

        webSocketService.notifyCallEvent(callId, "CALL_COMPLETED", call);
    }

    private Contact.ContactStatus mapDispositionToContactStatus(String disposition) {
        switch (disposition) {
            case "CONTACTED":
            case "SALE":
                return Contact.ContactStatus.CONTACTED;
            case "NO_ANSWER":
                return Contact.ContactStatus.NO_ANSWER;
            case "VOICEMAIL":
                return Contact.ContactStatus.NO_ANSWER;
            case "BUSY":
                return Contact.ContactStatus.BUSY;
            case "INVALID":
                return Contact.ContactStatus.INVALID;
            case "DO_NOT_CALL":
                return Contact.ContactStatus.DO_NOT_CALL;
            case "CALLBACK_SCHEDULED":
                return Contact.ContactStatus.PENDING;
            default:
                return Contact.ContactStatus.PENDING;
        }
    }

    private void calculateDuration(Call call) {
        if (call.getStartTime() != null && call.getEndTime() != null) {
            long seconds = ChronoUnit.SECONDS.between(call.getStartTime(), call.getEndTime());
            call.setDuration((int) seconds);
        }

        if (call.getAnswerTime() != null && call.getEndTime() != null) {
            long seconds = ChronoUnit.SECONDS.between(call.getAnswerTime(), call.getEndTime());
            call.setTalkDuration((int) seconds);
        }
    }

    private String generateRecordingPath(Call call) {
        LocalDateTime now = LocalDateTime.now();
        return String.format("/var/recordings/%d/%02d/%02d/%s.wav",
                now.getYear(),
                now.getMonthValue(),
                now.getDayOfMonth(),
                call.getCallId());
    }

    public Call getCallById(Long id) {
        return callRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with id: " + id));
    }

    public Call getCallByCallId(String callId) {
        return callRepository.findByCallId(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Call not found: " + callId));
    }

    public List<Call> getCallHistory(Pageable pageable) {
        return callRepository.findAll(pageable).getContent();
    }

    public List<Call> getCallsByAgent(Long agentId) {
        return callRepository.findByAgent_Id(agentId);
    }

    public List<Call> getCallsByCampaign(Long campaignId) {
        return callRepository.findByCampaign_Id(campaignId);
    }

    public List<Call> getCallsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return callRepository.findByDateRange(startDate, endDate);
    }

    public List<Call> getRecentCallsByAgent(Long agentId, int limit) {
        return callRepository.findRecentCallsByAgent(agentId, Pageable.ofSize(limit));
    }
}
