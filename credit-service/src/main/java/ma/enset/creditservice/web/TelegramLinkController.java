package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.enset.creditservice.dtos.LinkCodeResponseDTO;
import ma.enset.creditservice.dtos.LinkConfirmRequestDTO;
import ma.enset.creditservice.dtos.LinkCustomerDTO;
import ma.enset.creditservice.dtos.LinkStatusDTO;
import ma.enset.creditservice.services.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/telegram")
@AllArgsConstructor
public class TelegramLinkController {

    private TelegramLinkService service;

    // ---- CLIENT (session Angular authentifiée) ----
    @PostMapping("/link-code")
    @ResponseStatus(HttpStatus.CREATED)
    public LinkCodeResponseDTO linkCode(Authentication auth) {
        return service.generateCode(auth.getName());
    }

    @GetMapping("/link")
    public LinkStatusDTO status(Authentication auth) {
        return service.status(auth.getName());
    }

    @DeleteMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(Authentication auth) {
        service.unlink(auth.getName());
    }

    // ---- BOT (compte de service du chatbot) ----
    @PostMapping("/link/confirm")
    public LinkCustomerDTO confirm(@Valid @RequestBody LinkConfirmRequestDTO request) {
        return service.confirm(request.getCode(), request.getChatId());
    }

    @GetMapping("/link/by-chat/{chatId}")
    public LinkCustomerDTO byChat(@PathVariable String chatId) {
        return service.customerOf(chatId);
    }
}
