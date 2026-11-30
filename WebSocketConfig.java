package com.optomist.backend_app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${FRONTEND_ALLOWED_ORIGINS:}")
    private String frontendAllowedOrigins;

    @Value("${CORS_ALLOWED_ORIGINS:}")
    private String corsAllowedOrigins;

    @Value("${IP_ADDRESS:localhost}")
    private String ipAddress;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue", "/topic");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String allowedOrigins = frontendAllowedOrigins.isBlank()
            ? corsAllowedOrigins
            : frontendAllowedOrigins;
        boolean usingLocalDefaults = allowedOrigins.isBlank();
        if (usingLocalDefaults) {
            allowedOrigins = "http://localhost:4200,http://" + ipAddress + ":8099";
        }

        List<String> originPatterns = new ArrayList<>(Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList());
        String serverOrigin = "http://" + ipAddress + ":8099";
        if ((usingLocalDefaults || !"localhost".equalsIgnoreCase(ipAddress))
            && !originPatterns.contains(serverOrigin)) {
            originPatterns.add(serverOrigin);
        }

        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns(originPatterns.toArray(String[]::new));
    }
}