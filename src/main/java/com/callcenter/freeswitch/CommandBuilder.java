package com.callcenter.freeswitch;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class CommandBuilder {

    /**
     * Build originate command for manual dialing
     * Connects agent to customer directly
     */
    public String buildOriginateCommand(String agentExtension, String phoneNumber, String callerId, String uuid, Map<String, String> variables) {
        StringBuilder command = new StringBuilder("originate ");

        // Add channel variables
        command.append("{");
        command.append("origination_uuid=").append(uuid);
        command.append(",origination_caller_id_number=").append(callerId);

        // Add custom variables
        if (variables != null && !variables.isEmpty()) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                command.append(",").append(entry.getKey()).append("=").append(entry.getValue());
            }
        }

        command.append("}");

        // Call agent first
        command.append("user/").append(agentExtension);

        // Then bridge to customer
        command.append(" &bridge(sofia/gateway/proveedor/").append(phoneNumber).append(")");

        return command.toString();
    }

    /**
     * Build originate command for predictive dialing
     * Calls customer and parks the call
     */
    public String buildPredictiveOriginateCommand(String phoneNumber, String callerId, String uuid, Map<String, String> variables) {
        StringBuilder command = new StringBuilder("originate ");

        // Add channel variables
        command.append("{");
        command.append("origination_uuid=").append(uuid);
        command.append(",origination_caller_id_number=").append(callerId);
        command.append(",ignore_early_media=true");

        // Add custom variables
        if (variables != null && !variables.isEmpty()) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                command.append(",").append(entry.getKey()).append("=").append(entry.getValue());
            }
        }

        command.append("}");

        // Call customer and park
        command.append("sofia/gateway/proveedor/").append(phoneNumber);
        command.append(" &park()");

        return command.toString();
    }

    /**
     * Build originate command to call agent
     */
    public String buildCallAgentCommand(String agentExtension, String uuid, Map<String, String> variables) {
        StringBuilder command = new StringBuilder("originate ");

        // Add channel variables
        command.append("{");
        command.append("origination_uuid=").append(uuid);

        // Add custom variables
        if (variables != null && !variables.isEmpty()) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                command.append(",").append(entry.getKey()).append("=").append(entry.getValue());
            }
        }

        command.append("}");

        // Call agent and park
        command.append("user/").append(agentExtension);
        command.append(" &park()");

        return command.toString();
    }

    /**
     * Build uuid_bridge command
     * Connects two calls together
     */
    public String buildBridgeCommand(String uuid1, String uuid2) {
        return String.format("uuid_bridge %s %s", uuid1, uuid2);
    }

    /**
     * Build uuid_kill command
     * Hangs up a call
     */
    public String buildHangupCommand(String uuid) {
        return String.format("uuid_kill %s", uuid);
    }

    /**
     * Build uuid_kill command with cause
     */
    public String buildHangupCommand(String uuid, String cause) {
        return String.format("uuid_kill %s %s", uuid, cause);
    }

    /**
     * Build uuid_record command
     * Starts recording a call
     */
    public String buildRecordCommand(String uuid, String filePath) {
        return String.format("uuid_record %s start %s", uuid, filePath);
    }

    /**
     * Build uuid_record stop command
     * Stops recording a call
     */
    public String buildStopRecordCommand(String uuid, String filePath) {
        return String.format("uuid_record %s stop %s", uuid, filePath);
    }

    /**
     * Build uuid_transfer command
     * Transfers a call to another extension
     */
    public String buildTransferCommand(String uuid, String destination) {
        return String.format("uuid_transfer %s %s", uuid, destination);
    }

    /**
     * Build uuid_hold command
     * Puts a call on hold
     */
    public String buildHoldCommand(String uuid) {
        return String.format("uuid_hold %s", uuid);
    }

    /**
     * Build uuid_hold off command
     * Takes a call off hold
     */
    public String buildUnholdCommand(String uuid) {
        return String.format("uuid_hold off %s", uuid);
    }

    /**
     * Build status command
     * Gets FreeSWITCH status
     */
    public String buildStatusCommand() {
        return "status";
    }

    /**
     * Build show channels command
     * Lists all active channels
     */
    public String buildShowChannelsCommand() {
        return "show channels";
    }

    /**
     * Build show calls command
     * Lists all active calls
     */
    public String buildShowCallsCommand() {
        return "show calls";
    }

    /**
     * Create default variables map
     */
    public Map<String, String> createVariablesMap() {
        return new HashMap<>();
    }
}
