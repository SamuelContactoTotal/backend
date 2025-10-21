package com.callcenter.service;

import com.callcenter.freeswitch.CommandBuilder;
import com.callcenter.freeswitch.ESLClient;
import com.callcenter.exception.FreeSwitchException;
import org.freeswitch.esl.client.transport.message.EslMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class FreeSwitchService {

    private static final Logger logger = LoggerFactory.getLogger(FreeSwitchService.class);

    @Autowired
    private ESLClient eslClient;

    @Autowired
    private CommandBuilder commandBuilder;

    /**
     * Originate a call - Manual mode
     * Connects agent to customer directly
     */
    public String originateCall(String agentExtension, String phoneNumber, String callerId, Map<String, String> variables) {
        try {
            String uuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildOriginateCommand(agentExtension, phoneNumber, callerId, uuid, variables);

            logger.info("Originating call: Agent {} -> Customer {}", agentExtension, phoneNumber);
            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                String responseBody = response.getBodyLines().get(0);
                logger.debug("Originate response: {}", responseBody);

                if (responseBody.contains("ERR")) {
                    throw new FreeSwitchException("Failed to originate call: " + responseBody);
                }
            }

            return uuid;
        } catch (Exception e) {
            logger.error("Error originating call", e);
            throw new FreeSwitchException("Failed to originate call: " + e.getMessage());
        }
    }

    /**
     * Originate a call for predictive dialing
     * Calls customer and parks the call
     */
    public String originatePredictiveCall(String phoneNumber, String callerId, Map<String, String> variables) {
        try {
            String uuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildPredictiveOriginateCommand(phoneNumber, callerId, uuid, variables);

            logger.info("Originating predictive call to: {}", phoneNumber);
            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Predictive originate job ID: {}", jobId);

            return uuid;
        } catch (Exception e) {
            logger.error("Error originating predictive call", e);
            throw new FreeSwitchException("Failed to originate predictive call: " + e.getMessage());
        }
    }

    /**
     * Call an agent
     */
    public String callAgent(String agentExtension, Map<String, String> variables) {
        try {
            String uuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildCallAgentCommand(agentExtension, uuid, variables);

            logger.info("Calling agent: {}", agentExtension);
            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Call agent job ID: {}", jobId);

            return uuid;
        } catch (Exception e) {
            logger.error("Error calling agent", e);
            throw new FreeSwitchException("Failed to call agent: " + e.getMessage());
        }
    }

    /**
     * Bridge two calls together
     */
    public void bridgeCalls(String uuid1, String uuid2) {
        try {
            String command = commandBuilder.buildBridgeCommand(uuid1, uuid2);
            logger.info("Bridging calls: {} and {}", uuid1, uuid2);

            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                String responseBody = response.getBodyLines().get(0);
                logger.debug("Bridge response: {}", responseBody);

                if (responseBody.contains("ERR")) {
                    throw new FreeSwitchException("Failed to bridge calls: " + responseBody);
                }
            }
        } catch (Exception e) {
            logger.error("Error bridging calls", e);
            throw new FreeSwitchException("Failed to bridge calls: " + e.getMessage());
        }
    }

    /**
     * Hangup a call
     */
    public void hangupCall(String uuid) {
        try {
            String command = commandBuilder.buildHangupCommand(uuid);
            logger.info("Hanging up call: {}", uuid);

            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                String responseBody = response.getBodyLines().get(0);
                logger.debug("Hangup response: {}", responseBody);
            }
        } catch (Exception e) {
            logger.error("Error hanging up call", e);
            throw new FreeSwitchException("Failed to hangup call: " + e.getMessage());
        }
    }

    /**
     * Hangup a call with specific cause
     */
    public void hangupCall(String uuid, String cause) {
        try {
            String command = commandBuilder.buildHangupCommand(uuid, cause);
            logger.info("Hanging up call: {} with cause: {}", uuid, cause);

            eslClient.sendApiCommand(command);
        } catch (Exception e) {
            logger.error("Error hanging up call with cause", e);
            throw new FreeSwitchException("Failed to hangup call: " + e.getMessage());
        }
    }

    /**
     * Start recording a call
     */
    public void startRecording(String uuid, String filePath) {
        try {
            String command = commandBuilder.buildRecordCommand(uuid, filePath);
            logger.info("Starting recording for call: {} to {}", uuid, filePath);

            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Record job ID: {}", jobId);
        } catch (Exception e) {
            logger.error("Error starting recording", e);
            throw new FreeSwitchException("Failed to start recording: " + e.getMessage());
        }
    }

    /**
     * Stop recording a call
     */
    public void stopRecording(String uuid, String filePath) {
        try {
            String command = commandBuilder.buildStopRecordCommand(uuid, filePath);
            logger.info("Stopping recording for call: {}", uuid);

            eslClient.sendApiCommand(command);
        } catch (Exception e) {
            logger.error("Error stopping recording", e);
            throw new FreeSwitchException("Failed to stop recording: " + e.getMessage());
        }
    }

    /**
     * Transfer a call
     */
    public void transferCall(String uuid, String destination) {
        try {
            String command = commandBuilder.buildTransferCommand(uuid, destination);
            logger.info("Transferring call: {} to {}", uuid, destination);

            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                String responseBody = response.getBodyLines().get(0);
                logger.debug("Transfer response: {}", responseBody);

                if (responseBody.contains("ERR")) {
                    throw new FreeSwitchException("Failed to transfer call: " + responseBody);
                }
            }
        } catch (Exception e) {
            logger.error("Error transferring call", e);
            throw new FreeSwitchException("Failed to transfer call: " + e.getMessage());
        }
    }

    /**
     * Put a call on hold
     */
    public void holdCall(String uuid) {
        try {
            String command = commandBuilder.buildHoldCommand(uuid);
            logger.info("Holding call: {}", uuid);

            eslClient.sendApiCommand(command);
        } catch (Exception e) {
            logger.error("Error holding call", e);
            throw new FreeSwitchException("Failed to hold call: " + e.getMessage());
        }
    }

    /**
     * Take a call off hold
     */
    public void unholdCall(String uuid) {
        try {
            String command = commandBuilder.buildUnholdCommand(uuid);
            logger.info("Unholding call: {}", uuid);

            eslClient.sendApiCommand(command);
        } catch (Exception e) {
            logger.error("Error unholding call", e);
            throw new FreeSwitchException("Failed to unhold call: " + e.getMessage());
        }
    }

    /**
     * Get FreeSWITCH status
     */
    public String getStatus() {
        try {
            String command = commandBuilder.buildStatusCommand();
            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                return String.join("\n", response.getBodyLines());
            }

            return "No status available";
        } catch (Exception e) {
            logger.error("Error getting status", e);
            throw new FreeSwitchException("Failed to get status: " + e.getMessage());
        }
    }

    /**
     * Check if FreeSWITCH is connected
     */
    public boolean isConnected() {
        return eslClient.isConnected();
    }

    /**
     * SPY MODE (Vigía) - Admin listens to call, cannot be heard
     * Admin hears both agent and client, but they don't hear admin
     */
    public String spyCall(String targetCallUuid, String adminExtension) {
        try {
            String adminUuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildOriginateMonitorCommand(adminExtension, targetCallUuid, "spy");

            logger.info("Starting SPY monitoring: Admin {} -> Call {}", adminExtension, targetCallUuid);
            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Spy job ID: {}", jobId);

            return adminUuid;
        } catch (Exception e) {
            logger.error("Error starting spy mode", e);
            throw new FreeSwitchException("Failed to start spy mode: " + e.getMessage());
        }
    }

    /**
     * WHISPER MODE (Susurro) - Admin speaks to agent only
     * Admin hears everyone, agent hears admin, client doesn't hear admin
     */
    public String whisperCall(String targetCallUuid, String adminExtension) {
        try {
            String adminUuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildOriginateMonitorCommand(adminExtension, targetCallUuid, "whisper");

            logger.info("Starting WHISPER monitoring: Admin {} -> Call {}", adminExtension, targetCallUuid);
            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Whisper job ID: {}", jobId);

            return adminUuid;
        } catch (Exception e) {
            logger.error("Error starting whisper mode", e);
            throw new FreeSwitchException("Failed to start whisper mode: " + e.getMessage());
        }
    }

    /**
     * BARGE MODE (Tripartita) - Admin joins as full participant
     * Everyone hears everyone (admin, agent, client)
     */
    public String bargeCall(String targetCallUuid, String adminExtension) {
        try {
            String adminUuid = UUID.randomUUID().toString();
            String command = commandBuilder.buildOriginateMonitorCommand(adminExtension, targetCallUuid, "barge");

            logger.info("Starting BARGE monitoring: Admin {} -> Call {}", adminExtension, targetCallUuid);
            String jobId = eslClient.sendBgApiCommand(command);
            logger.debug("Barge job ID: {}", jobId);

            // After admin answers, we need to bridge them in
            // This will be handled by checking when the admin leg is answered
            // and then calling bridgeAdminCall

            return adminUuid;
        } catch (Exception e) {
            logger.error("Error starting barge mode", e);
            throw new FreeSwitchException("Failed to start barge mode: " + e.getMessage());
        }
    }

    /**
     * Bridge admin call for BARGE mode
     * Called after admin answers to join them into the conference
     */
    public void bridgeAdminCall(String adminCallUuid, String targetCallUuid) {
        try {
            String command = commandBuilder.buildBargeCommand(adminCallUuid, targetCallUuid);
            logger.info("Bridging admin {} into call {}", adminCallUuid, targetCallUuid);

            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                String responseBody = response.getBodyLines().get(0);
                logger.debug("Bridge admin response: {}", responseBody);

                if (responseBody.contains("ERR")) {
                    throw new FreeSwitchException("Failed to bridge admin: " + responseBody);
                }
            }
        } catch (Exception e) {
            logger.error("Error bridging admin call", e);
            throw new FreeSwitchException("Failed to bridge admin call: " + e.getMessage());
        }
    }

    /**
     * Get all active channels (for monitoring)
     */
    public String getActiveChannels() {
        try {
            String command = commandBuilder.buildShowChannelsCommand();
            EslMessage response = eslClient.sendApiCommand(command);

            if (response != null && response.getBodyLines() != null && !response.getBodyLines().isEmpty()) {
                return String.join("\n", response.getBodyLines());
            }

            return "No active channels";
        } catch (Exception e) {
            logger.error("Error getting active channels", e);
            throw new FreeSwitchException("Failed to get active channels: " + e.getMessage());
        }
    }
}
