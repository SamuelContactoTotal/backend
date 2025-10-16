package com.callcenter.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Configuration for SIP WebSocket proxy
 * This creates a /sip endpoint that proxies WebSocket connections to FreeSWITCH
 *
 * DISABLED: Frontend connects directly to FreeSWITCH, proxy not needed
 */
// @Configuration
// @EnableWebSocket
public class SipWebSocketProxyConfig implements WebSocketConfigurer {

    @Autowired
    private SipWebSocketProxyHandler sipWebSocketProxyHandler;

    @Value("${websocket.allowed-origins}")
    private String allowedOrigins;

    @Override
    public void registerWebSocketHandlers(@NonNull WebSocketHandlerRegistry registry) {
        registry.addHandler(sipWebSocketProxyHandler, "/sip")
                .setAllowedOriginPatterns(allowedOrigins.split(","));
    }
}
