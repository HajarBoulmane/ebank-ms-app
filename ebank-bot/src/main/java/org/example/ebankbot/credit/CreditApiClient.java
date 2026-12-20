package org.example.ebankbot.credit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

/**
 * Appels REST du chatbot vers le credit-service pour l'association Telegram (step 9).
 * Toujours avec le token du compte de service (rôle BOT).
 */
@Component
public class CreditApiClient {

    public record CustomerRef(String customerId) {}

    private final RestClient rest;
    private final BotTokenProvider tokens;

    public CreditApiClient(@Value("${credit.service.url}") String baseUrl, BotTokenProvider tokens) {
        this.rest = RestClient.builder().baseUrl(baseUrl).build();
        this.tokens = tokens;
    }

    /** Valide le code saisi dans Telegram. Vide si le code est invalide, expiré ou déjà utilisé. */
    public Optional<String> confirmLink(String code, String chatId) {
        try {
            CustomerRef ref = rest.post()
                    .uri("/api/telegram/link/confirm")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.getToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("code", code, "chatId", chatId))
                    .retrieve()
                    .body(CustomerRef.class);
            return Optional.ofNullable(ref).map(CustomerRef::customerId);
        } catch (HttpClientErrorException.BadRequest e) {
            return Optional.empty();
        }
    }

    /** Quel client E-Bank est associé à ce chat Telegram ? Vide si aucun. */
    public Optional<String> customerOf(String chatId) {
        try {
            CustomerRef ref = rest.get()
                    .uri("/api/telegram/link/by-chat/{chatId}", chatId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.getToken())
                    .retrieve()
                    .body(CustomerRef.class);
            return Optional.ofNullable(ref).map(CustomerRef::customerId);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
