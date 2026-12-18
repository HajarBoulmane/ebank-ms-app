package ma.enset.creditservice.services;

import lombok.AllArgsConstructor;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.entities.TelegramLinkCode;
import ma.enset.creditservice.repositories.TelegramLinkCodeRepository;
import ma.enset.creditservice.repositories.TelegramLinkRepository;
import ma.enset.creditservice.dtos.LinkCodeResponseDTO;
import ma.enset.creditservice.dtos.LinkCustomerDTO;
import ma.enset.creditservice.dtos.LinkStatusDTO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
@AllArgsConstructor
public class TelegramLinkService {

    // sans caractères ambigus (0/O, 1/I)
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration CODE_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private TelegramLinkRepository linkRepository;
    private TelegramLinkCodeRepository codeRepository;

    /** Appelé par le client connecté : l'identité vient du JWT, jamais d'un paramètre. */
    public LinkCodeResponseDTO generateCode(String customerId) {
        codeRepository.deleteByCustomerIdAndUsedFalse(customerId);   // un seul code actif par client
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        Instant expiresAt = Instant.now().plus(CODE_TTL);
        codeRepository.save(new TelegramLinkCode(sb.toString(), customerId, expiresAt, false));
        return new LinkCodeResponseDTO(sb.toString(), expiresAt);
    }

    @Transactional(readOnly = true)
    public LinkStatusDTO status(String customerId) {
        return linkRepository.findByCustomerId(customerId)
                .map(l -> new LinkStatusDTO(true, l.getLinkedAt()))
                .orElse(new LinkStatusDTO(false, null));
    }

    public void unlink(String customerId) {
        linkRepository.deleteByCustomerId(customerId);
    }

    /** Appelé par le chatbot (rôle BOT) quand l'utilisateur envoie son code sur Telegram. */
    public LinkCustomerDTO confirm(String code, String chatId) {
        TelegramLinkCode c = codeRepository.findById(code.trim().toUpperCase())
                .filter(x -> !x.isUsed() && x.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code invalide ou expiré"));
        c.setUsed(true);

        // un client <-> un seul compte Telegram, et inversement
        linkRepository.deleteByCustomerId(c.getCustomerId());
        linkRepository.deleteByChatId(chatId);
        linkRepository.flush();   // Hibernate fait les INSERT avant les DELETE : on force l'ordre
        linkRepository.save(TelegramLink.builder()
                .id(UUID.randomUUID().toString())
                .customerId(c.getCustomerId())
                .chatId(chatId)
                .linkedAt(Instant.now())
                .build());
        return new LinkCustomerDTO(c.getCustomerId());
    }

    /** Appelé par le chatbot : quel client se cache derrière ce chatId ? */
    @Transactional(readOnly = true)
    public LinkCustomerDTO customerOf(String chatId) {
        return linkRepository.findByChatId(chatId)
                .map(l -> new LinkCustomerDTO(l.getCustomerId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte Telegram non associé"));
    }
}
