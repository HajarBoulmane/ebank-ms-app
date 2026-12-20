package org.example.ebankbot.credit;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ajoute le token Keycloak du bot aux requêtes MCP, uniquement vers le credit-service
 * (le token n'est jamais envoyé à customer-service ni à ebank-service).
 */
@Configuration
public class McpAuthConfig {

    @Bean
    McpSyncHttpClientRequestCustomizer creditServiceAuth(BotTokenProvider tokens,
                                                         @Value("${credit.service.url}") String creditServiceUrl) {
        return (builder, method, endpoint, body, context) -> {
            if (endpoint.toString().startsWith(creditServiceUrl)) {
                builder.header("Authorization", "Bearer " + tokens.getToken());
            }
        };
    }
}
