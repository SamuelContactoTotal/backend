package com.callcenter.dialer;

import com.callcenter.model.AgentStatus;
import com.callcenter.model.Call;
import com.callcenter.model.Campaign;
import com.callcenter.model.Contact;
import com.callcenter.model.User;
import com.callcenter.repository.CallRepository;
import com.callcenter.service.AgentService;
import com.callcenter.service.CampaignService;
import com.callcenter.service.ContactService;
import com.callcenter.service.FreeSwitchService;
import com.callcenter.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Progressive Dialer
 *
 * Automatically dials one contact per available agent.
 * Waits for the customer to answer before connecting to the agent.
 * Ensures agents are not idle between calls.
 *
 * Runs every 5 seconds.
 */
@Component
public class ProgressiveDialer {

    private static final Logger logger = LoggerFactory.getLogger(ProgressiveDialer.class);

    @Autowired
    private CampaignService campaignService;

    @Autowired
    private ContactService contactService;

    @Autowired
    private AgentService agentService;

    @Autowired
    private FreeSwitchService freeSwitchService;

    @Autowired
    private CallRepository callRepository;

    @Autowired
    private WebSocketService webSocketService;

    @Scheduled(fixedDelay = 5000) // Run every 5 seconds
    @Transactional
    public void runProgressiveDialer() {
        try {
            // Get all active progressive campaigns
            List<Campaign> activeCampaigns = campaignService.getActiveProgressiveCampaigns();

            if (activeCampaigns.isEmpty()) {
                return;
            }

            logger.debug("Running progressive dialer for {} campaigns", activeCampaigns.size());

            for (Campaign campaign : activeCampaigns) {
                processProgressiveCampaign(campaign);
            }

        } catch (Exception e) {
            logger.error("Error in progressive dialer", e);
        }
    }

    private void processProgressiveCampaign(Campaign campaign) {
        try {
            logger.debug("Processing progressive campaign: {}", campaign.getName());

            // Get available agents for this campaign
            List<User> availableAgents = agentService.getAvailableAgentsForCampaign(campaign.getId());

            if (availableAgents.isEmpty()) {
                logger.debug("No available agents for campaign: {}", campaign.getName());
                return;
            }

            logger.info("Found {} available agents for campaign: {}", availableAgents.size(), campaign.getName());

            // For each available agent, get one contact and make a call
            for (User agent : availableAgents) {
                Contact contact = contactService.getNextPendingContact(campaign.getId(), campaign.getMaxAttempts());

                if (contact == null) {
                    logger.debug("No more pending contacts for campaign: {}", campaign.getName());
                    break;
                }

                // Initiate the call
                initiateProgressiveCall(campaign, agent, contact);
            }

        } catch (Exception e) {
            logger.error("Error processing progressive campaign: {}", campaign.getName(), e);
        }
    }

    private void initiateProgressiveCall(Campaign campaign, User agent, Contact contact) {
        try {
            logger.info("Initiating progressive call: Agent {} -> Contact {} ({})",
                    agent.getUsername(), contact.getFirstName() + " " + contact.getLastName(), contact.getPhoneNumber());

            // Create call record
            Call call = new Call();
            call.setCallId(UUID.randomUUID().toString());
            call.setAgentId(agent.getId());
            call.setContactId(contact.getId());
            call.setCampaignId(campaign.getId());
            call.setPhoneNumber(contact.getPhoneNumber());
            call.setStatus(Call.CallStatus.INITIATED);
            call.setStartTime(LocalDateTime.now());

            Call savedCall = callRepository.save(call);

            // Build variables
            Map<String, String> variables = new HashMap<>();
            variables.put("call_id", savedCall.getCallId());
            variables.put("campaign_id", campaign.getId().toString());
            variables.put("contact_id", contact.getId().toString());
            variables.put("agent_id", agent.getId().toString());

            // Determine caller ID
            String callerId = campaign.getCallerId() != null ? campaign.getCallerId() : "Unknown";

            // Originate call to connect agent with customer
            String sipCallId = freeSwitchService.originateCall(
                    agent.getSipExtension(),
                    contact.getPhoneNumber(),
                    callerId,
                    variables
            );

            // Update call with SIP call ID
            savedCall.setSipCallId(sipCallId);
            savedCall.setStatus(Call.CallStatus.DIALING);
            callRepository.save(savedCall);

            // Update agent status to BUSY
            agentService.updateAgentStatus(agent.getId(), AgentStatus.Status.BUSY, campaign.getId(), null);

            // Increment contact attempts
            contactService.incrementContactAttempts(contact.getId());

            // Notify via WebSocket
            webSocketService.notifyCallEvent(savedCall.getCallId(), "CALL_INITIATED", savedCall);
            webSocketService.sendToUser(agent.getId(), "CALL_INITIATED", savedCall);
            webSocketService.notifyContactAssigned(agent.getId(), contact);

            logger.info("Progressive call initiated successfully: {}", savedCall.getCallId());

        } catch (Exception e) {
            logger.error("Error initiating progressive call", e);
        }
    }
}
