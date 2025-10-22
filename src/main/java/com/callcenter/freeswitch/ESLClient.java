package com.callcenter.freeswitch;

import com.callcenter.exception.FreeSwitchException;
import org.freeswitch.esl.client.inbound.Client;
import org.freeswitch.esl.client.transport.message.EslMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class ESLClient {

    private static final Logger logger = LoggerFactory.getLogger(ESLClient.class);

    @Value("${freeswitch.esl.host}")
    private String eslHost;

    @Value("${freeswitch.esl.port}")
    private int eslPort;

    @Value("${freeswitch.esl.password}")
    private String eslPassword;

    @Autowired
    private EventListener eventListener;

    private Client client;
    private volatile boolean connected = false;

    @PostConstruct
    public void init() {
        // Connect to FreeSWITCH in a separate thread to avoid blocking application startup
        new Thread(() -> {
            try {
                Thread.sleep(2000); // Small delay to allow app to start
                connect();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("FreeSWITCH connection thread interrupted");
            } catch (Exception e) {
                logger.warn("FreeSWITCH connection failed - telephony features will not be available: {}", e.getMessage());
                // Don't throw exception - allow app to start without FreeSWITCH
            }
        }, "FreeSWITCH-Connect").start();

        logger.info("FreeSWITCH connection initiated in background");
    }

    public synchronized void connect() {
        try {
            if (client != null && connected) {
                logger.debug("Already connected to FreeSWITCH ESL");
                return;
            }

            logger.info("Connecting to FreeSWITCH ESL at {}:{}", eslHost, eslPort);
            client = new Client();
            client.connect(eslHost, eslPort, eslPassword, 10);
            connected = true;
            logger.info("ESL connection established");

            // Subscribe to events
            subscribeToEvents();

            // Start event listener in a separate thread
            Thread listenerThread = new Thread(() -> eventListener.startListening(client), "FreeSWITCH-EventListener");
            listenerThread.setDaemon(false); // Keep thread alive
            listenerThread.start();
            logger.info("EventListener thread started");

            logger.info("Successfully connected to FreeSWITCH ESL");
        } catch (Exception e) {
            connected = false;
            logger.warn("Failed to connect to FreeSWITCH ESL at {}:{} - {}. Telephony features will not be available.", eslHost, eslPort, e.getMessage());
            // Don't throw exception - allow app to continue without FreeSWITCH
        }
    }

    private void subscribeToEvents() {
        try {
            // Subscribe to specific events we care about
            String events = "CHANNEL_CREATE CHANNEL_ANSWER CHANNEL_HANGUP CHANNEL_BRIDGE CHANNEL_UNBRIDGE CHANNEL_STATE HEARTBEAT";
            client.setEventSubscriptions("plain", events);
            logger.info("Subscribed to FreeSWITCH events: {}", events);

            // Verify subscription
            logger.info("Event subscription completed successfully");
        } catch (Exception e) {
            logger.error("Failed to subscribe to events", e);
        }
    }

    public EslMessage sendApiCommand(String command) {
        if (!isConnected()) {
            logger.warn("Not connected to FreeSWITCH, attempting to reconnect...");
            connect();
        }

        try {
            logger.debug("Sending API command: {}", command);
            EslMessage response = client.sendSyncApiCommand(command, "");
            logger.debug("Received response: {}", response.getBodyLines());
            return response;
        } catch (Exception e) {
            logger.error("Error sending API command: {}", command, e);
            throw new FreeSwitchException("Error sending command to FreeSWITCH: " + e.getMessage());
        }
    }

    public String sendBgApiCommand(String command) {
        if (!isConnected()) {
            logger.warn("Not connected to FreeSWITCH, attempting to reconnect...");
            connect();
        }

        try {
            logger.debug("Sending Background API command: {}", command);
            String jobId = client.sendAsyncApiCommand(command, "");
            logger.debug("Received job ID: {}", jobId);
            return jobId;
        } catch (Exception e) {
            logger.error("Error sending background API command: {}", command, e);
            throw new FreeSwitchException("Error sending background command to FreeSWITCH: " + e.getMessage());
        }
    }

    public boolean isConnected() {
        return connected && client != null;
    }

    public synchronized void reconnect() {
        logger.info("Attempting to reconnect to FreeSWITCH ESL...");
        disconnect();
        try {
            Thread.sleep(5000); // Wait 5 seconds before reconnecting
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        connect();
    }

    @PreDestroy
    public synchronized void disconnect() {
        if (client != null) {
            try {
                logger.info("Disconnecting from FreeSWITCH ESL");
                client.close();
                connected = false;
            } catch (Exception e) {
                logger.error("Error disconnecting from FreeSWITCH", e);
            }
        }
    }

    public Client getClient() {
        return client;
    }
}
