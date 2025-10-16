package com.callcenter.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket proxy handler that forwards SIP WebSocket traffic to FreeSWITCH
 * This allows the frontend to connect to the backend's ngrok URL for both
 * API and SIP traffic, avoiding the need for a separate ngrok tunnel
 */
@Component
public class SipWebSocketProxyHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(SipWebSocketProxyHandler.class);

    @Value("${freeswitch.ws.url:ws://localhost:5066}")
    private String freeswitchWsUrl;

    // Map of client sessions to FreeSWITCH sessions
    private final ConcurrentHashMap<String, WebSocketSession> freeswitchSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession clientSession) throws Exception {
        logger.info("SIP WebSocket proxy: Client connected - {}", clientSession.getId());

        try {
            // Connect to FreeSWITCH
            StandardWebSocketClient wsClient = new StandardWebSocketClient();

            WebSocketSession freeswitchSession = wsClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) {
                        // Forward messages from FreeSWITCH to client
                        try {
                            if (clientSession.isOpen()) {
                                clientSession.sendMessage(message);
                                logger.debug("Forwarded message from FreeSWITCH to client: {} bytes", message.getPayloadLength());
                            }
                        } catch (IOException e) {
                            logger.error("Error forwarding message from FreeSWITCH to client", e);
                        }
                    }

                    @Override
                    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
                        logger.info("FreeSWITCH connection closed: {}", status);
                        try {
                            if (clientSession.isOpen()) {
                                clientSession.close();
                            }
                        } catch (IOException e) {
                            logger.error("Error closing client session", e);
                        }
                        freeswitchSessions.remove(clientSession.getId());
                    }

                    @Override
                    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
                        logger.error("FreeSWITCH transport error", exception);
                    }
                },
                freeswitchWsUrl
            ).get();

            freeswitchSessions.put(clientSession.getId(), freeswitchSession);
            logger.info("SIP WebSocket proxy: Connected to FreeSWITCH at {}", freeswitchWsUrl);

        } catch (Exception e) {
            logger.error("Failed to connect to FreeSWITCH at {}", freeswitchWsUrl, e);
            clientSession.close(CloseStatus.SERVER_ERROR);
        }
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession clientSession, @NonNull TextMessage message) throws Exception {
        // Forward messages from client to FreeSWITCH
        WebSocketSession freeswitchSession = freeswitchSessions.get(clientSession.getId());

        if (freeswitchSession != null && freeswitchSession.isOpen()) {
            freeswitchSession.sendMessage(message);
            logger.debug("Forwarded message from client to FreeSWITCH: {} bytes", message.getPayloadLength());
        } else {
            logger.warn("No active FreeSWITCH session for client {}", clientSession.getId());
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession clientSession, @NonNull CloseStatus status) {
        logger.info("SIP WebSocket proxy: Client disconnected - {} ({})", clientSession.getId(), status);

        WebSocketSession freeswitchSession = freeswitchSessions.remove(clientSession.getId());
        if (freeswitchSession != null && freeswitchSession.isOpen()) {
            try {
                freeswitchSession.close();
            } catch (IOException e) {
                logger.error("Error closing FreeSWITCH session", e);
            }
        }
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession clientSession, @NonNull Throwable exception) {
        logger.error("SIP WebSocket proxy: Transport error for client {}", clientSession.getId(), exception);
    }
}
