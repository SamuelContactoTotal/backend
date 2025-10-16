package com.callcenter.config;

import com.callcenter.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.security.Principal;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${websocket.allowed-origins}")
    private String allowedOrigins;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Enable a simple in-memory message broker
        registry.enableSimpleBroker("/topic", "/queue");
        // Set application destination prefix
        registry.setApplicationDestinationPrefixes("/app");
        // Set user destination prefix
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins.split(","))
                .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

                if (accessor != null) {
                    // Handle CONNECT command - extract JWT and set user
                    if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                        String authToken = accessor.getFirstNativeHeader("Authorization");

                        if (authToken != null && authToken.startsWith("Bearer ")) {
                            String jwt = authToken.substring(7);

                            try {
                                if (jwtTokenProvider.validateToken(jwt)) {
                                    String username = jwtTokenProvider.getUsernameFromToken(jwt);

                                    // Create a Principal with the username
                                    Principal principal = () -> username;
                                    accessor.setUser(principal);

                                    // Store username in session attributes for future messages
                                    if (accessor.getSessionAttributes() != null) {
                                        accessor.getSessionAttributes().put("username", username);
                                    }

                                    System.out.println("WebSocket CONNECT: Set user " + username);
                                }
                            } catch (Exception e) {
                                System.err.println("Error validating JWT in WebSocket CONNECT: " + e.getMessage());
                            }
                        }
                    }
                    // For all other commands (SEND, SUBSCRIBE, etc.), restore the user from session attributes
                    else {
                        if (accessor.getUser() == null) {
                            String username = (String) accessor.getSessionAttributes().get("username");
                            if (username != null) {
                                Principal principal = () -> username;
                                accessor.setUser(principal);
                                System.out.println("WebSocket " + accessor.getCommand() + ": Restored user " + username + " from session");
                            } else {
                                System.err.println("WebSocket " + accessor.getCommand() + ": No user in session!");
                            }
                        }
                    }
                }

                return message;
            }
        });
    }
}
