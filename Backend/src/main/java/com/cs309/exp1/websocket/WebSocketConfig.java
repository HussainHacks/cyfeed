package com.cs309.exp1.websocket;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import java.util.Map;

/**
 * WebSocketConfig
 * 
 * Central Spring configuration class responsible for initializing and registering
 * standard Jakarta WebSocket endpoints (JSR-356) and Spring WebSocketHandlers
 * within the Spring Boot application container.
 * 
 * <p>Key Responsibilities:</p>
 * <ul>
 *   <li>Exposes the {@link ServerEndpointExporter} bean required by embedded Tomcat to discover
 *       classes decorated with {@code @ServerEndpoint}.</li>
 *   <li>Registers custom WebSocketHandlers (e.g., NotificationSocket) via {@link WebSocketConfigurer}.</li>
 * </ul>
 * 
 * @author Syed Hussain (syedhuss)
 * @version 1.0
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private NotificationSocket notificationSocket;

    /**
     * Instantiates and registers the ServerEndpointExporter bean.
     * 
     * <p>When using an embedded servlet container such as Apache Tomcat in Spring Boot,
     * this exporter bean automatically detects and registers all Beans that are annotated
     * with {@code @ServerEndpoint(value = "...")} (e.g., {@link ChatSocket}).</p>
     * 
     * @return a new instance of {@link ServerEndpointExporter}
     */
    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(notificationSocket, "/ws/notifications")
                .addInterceptors(new HandshakeInterceptor() {
                    @Override
                    public boolean beforeHandshake(ServerHttpRequest req, ServerHttpResponse res, WebSocketHandler h, Map<String, Object> attrs) {
                        String id = UriComponentsBuilder.fromUri(req.getURI())
                                .build().getQueryParams().getFirst("userId");
                        try {
                            attrs.put("userId", Long.parseLong(id));
                            return true;
                        } catch (Exception e) {
                            return false;
                        }
                    }

                    @Override
                    public void afterHandshake(ServerHttpRequest req, ServerHttpResponse res,
                                               WebSocketHandler h, Exception ex) { }
                })
                .setAllowedOrigins("*");
    }
}
