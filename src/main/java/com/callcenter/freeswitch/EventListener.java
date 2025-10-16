package com.callcenter.freeswitch;

import org.freeswitch.esl.client.inbound.Client;
import org.freeswitch.esl.client.transport.event.EslEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EventListener {

    private static final Logger logger = LoggerFactory.getLogger(EventListener.class);

    @Autowired
    private EventHandler eventHandler;

    private volatile boolean listening = false;

    public void startListening(Client client) {
        listening = true;
        logger.info("Started listening for FreeSWITCH events");

        // TODO: Implement event listening based on correct FreeSWITCH ESL API version
        logger.warn("Event listening not yet implemented - requires FreeSWITCH ESL API verification");

        /* COMMENTED OUT - API method not available in current FreeSWITCH ESL version
        while (listening && client != null) {
            try {
                EslEvent event = client.recvEvent();

                if (event != null) {
                    String eventName = event.getEventName();
                    logger.debug("Received event: {}", eventName);

                    // Process event asynchronously
                    processEventAsync(event);
                }

                // Small delay to avoid spinning
                Thread.sleep(100);
            } catch (Exception e) {
                logger.error("Error reading event from queue", e);
                // Wait before retrying
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        */

        logger.info("Stopped listening for FreeSWITCH events");
    }

    private void processEventAsync(EslEvent event) {
        // Process event in a separate thread to avoid blocking
        new Thread(() -> {
            try {
                String eventName = event.getEventName();

                switch (eventName) {
                    case "CHANNEL_CREATE":
                        eventHandler.handleChannelCreate(event);
                        break;
                    case "CHANNEL_ANSWER":
                        eventHandler.handleChannelAnswer(event);
                        break;
                    case "CHANNEL_HANGUP":
                        eventHandler.handleChannelHangup(event);
                        break;
                    case "CHANNEL_BRIDGE":
                        eventHandler.handleChannelBridge(event);
                        break;
                    case "CHANNEL_UNBRIDGE":
                        eventHandler.handleChannelUnbridge(event);
                        break;
                    case "HEARTBEAT":
                        eventHandler.handleHeartbeat(event);
                        break;
                    case "CHANNEL_STATE":
                        // Handle channel state changes
                        String channelState = event.getEventHeaders().get("Channel-State");
                        if ("CS_ROUTING".equals(channelState)) {
                            eventHandler.handleChannelRouting(event);
                        }
                        break;
                    default:
                        // Log other events at trace level
                        logger.trace("Unhandled event: {}", eventName);
                        break;
                }
            } catch (Exception e) {
                logger.error("Error processing event: {}", event.getEventName(), e);
            }
        }).start();
    }

    public void stopListening() {
        listening = false;
        logger.info("Stopping event listener");
    }

    public boolean isListening() {
        return listening;
    }
}
