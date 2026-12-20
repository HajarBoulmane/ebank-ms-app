package org.example.ebankbot.credit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

/**
 * Token OAuth 2.0 du chatbot (client_credentials, client "ebank-bot" dans Keycloak).
 * Ce compte de service porte le rôle BOT : c'est lui qui prouve au credit-service
 * que l'appel vient bien du connecteur Telegram et pas d'un utilisateur.
 */
@Component
public class BotTokenProvider {

    private final RestClient restClient = RestClient.create();
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant expiresAt = Instant.EPOCH;

    public BotTokenProvider(@Value("${keycloak.token-url}") String tokenUrl,
                            @Value("${keycloak.bot.client-id}") String clientId,
                            @Value("${keycloak.bot.client-secret}") String clientSecret) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getToken() {
        if (token == null || Instant.now().isAfter(expiresAt.minusSeconds(30))) {
            refresh();
        }
        return token;
    }

    private void refresh() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        Map<String, Object> response = restClient.post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});

        if (response == null || response.get("access_token") == null) {
            throw new IllegalStateException("Keycloak n'a pas renvoyé de token pour le client " + clientId);
        }
        token = response.get("access_token").toString();
        long expiresIn = response.get("expires_in") instanceof Number n ? n.longValue() : 60;
        expiresAt = Instant.now().plusSeconds(expiresIn);
    }
}
