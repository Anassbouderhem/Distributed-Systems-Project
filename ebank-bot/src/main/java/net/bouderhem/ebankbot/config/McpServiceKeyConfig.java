package net.bouderhem.ebankbot.config;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

@Configuration
public class McpServiceKeyConfig {

    @Bean
    McpSyncHttpClientRequestCustomizer serviceKeyCustomizer(
            @Value("${bot.service-key}") String serviceKey,
            @Value("${spring.ai.mcp.client.streamable-http.connections.credit.url}") String creditUrl) {
        URI credit = URI.create(creditUrl);
        return (builder, method, endpoint, body, context) -> {
            if (endpoint.getHost().equals(credit.getHost()) && endpoint.getPort() == credit.getPort()) {
                builder.header("X-Service-Key", serviceKey);
            }
        };
    }
}