package com.smartassess.notification.security;

import io.jsonwebtoken.Claims;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {
    private final JwtAuthenticationFilter jwtHelper;

    public WebSocketAuthInterceptor(JwtAuthenticationFilter jwtHelper) {
        this.jwtHelper = jwtHelper;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                String tokenParam = accessor.getFirstNativeHeader("token");
                if (tokenParam != null && !tokenParam.isBlank()) {
                    authHeader = "Bearer " + tokenParam;
                }
            }
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    Claims claims = jwtHelper.parseToken(authHeader.substring(7));
                    @SuppressWarnings("unchecked")
                    List<String> roles = (List<String>) claims.get("roles");
                    var authorities = roles == null ? List.<SimpleGrantedAuthority>of()
                            : roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
                    String userId = claims.get("uid", String.class);
                    var authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                    accessor.setUser(authentication);
                } catch (Exception exception) {
                    throw new SecurityException("Invalid WebSocket authentication token");
                }
            } else {
                throw new SecurityException("Missing WebSocket authentication token");
            }
        }
        return message;
    }
}
