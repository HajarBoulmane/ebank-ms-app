package org.example.ebankbot.telegram;

import jakarta.annotation.PostConstruct;

import org.example.ebankbot.agents.EbankAiAgent;
import org.example.ebankbot.credit.Reply;
import org.example.ebankbot.credit.TelegramCreditFlow;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class TelegramBot extends TelegramLongPollingBot {

    @Value("${telegram.token}")
    private String token;

    private final EbankAiAgent agent;
    private final TelegramCreditFlow creditFlow;

    public TelegramBot(EbankAiAgent agent, TelegramCreditFlow creditFlow) {
        this.agent = agent;
        this.creditFlow = creditFlow;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegramRequest) {
        // Clic sur un bouton « Confirmer » / « Annuler »
        if (telegramRequest.hasCallbackQuery()) {
            handleCallback(telegramRequest.getCallbackQuery());
            return;
        }
        if (!telegramRequest.hasMessage()) return;

        Message message = telegramRequest.getMessage();
        Long chatId = message.getChatId();

        try {
            String messageText = message.getText();

            // Commandes (/link, /credit, ...) et saisie guidée d'une demande de crédit :
            // gérées par le code du bot, sans passer par le LLM.
            if (messageText != null) {
                Optional<Reply> reply = creditFlow.onText(chatId, messageText);
                if (reply.isPresent()) {
                    sendReply(chatId, reply.get());
                    return;
                }
            }

            String caption = null;
            List<Media> mediaList = new ArrayList<>();

            if (message.hasPhoto()) {
                caption = message.getCaption() != null
                        ? message.getCaption()
                        : "What do you see in this image?";

                // Telegram envoie plusieurs tailles : la dernière = meilleure résolution
                List<PhotoSize> photos = message.getPhoto();
                PhotoSize best = photos.get(photos.size() - 1);

                org.telegram.telegrambots.meta.api.objects.File tgFile =
                        execute(new GetFile(best.getFileId()));

                try (InputStream in = downloadFileAsStream(tgFile)) {
                    byte[] bytes = in.readAllBytes();
                    mediaList.add(new Media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(bytes)));
                }
            }

            String query = messageText != null ? messageText : caption;
            if (query == null) return; // sticker, audio, etc. : on ignore

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();

            sendTypingQuestion(chatId);
            String answer = agent.chat(new Prompt(userMessage));
            sendTextMessage(chatId, answer);

        } catch (Exception e) {
            e.printStackTrace();
            try {
                sendTextMessage(chatId, "Désolé, une erreur est survenue. Réessaie dans un instant.");
            } catch (Exception ignored) {
            }
        }
    }

    private void handleCallback(CallbackQuery callback) {
        Long chatId = callback.getMessage().getChatId();
        try {
            // arrête l'indicateur de chargement du bouton
            execute(AnswerCallbackQuery.builder().callbackQueryId(callback.getId()).build());
            // retire les boutons du message cliqué : un seul clic possible
            execute(EditMessageReplyMarkup.builder()
                    .chatId(chatId.toString())
                    .messageId(callback.getMessage().getMessageId())
                    .replyMarkup(InlineKeyboardMarkup.builder().keyboard(Collections.emptyList()).build())
                    .build());
            sendReply(chatId, creditFlow.onCallback(chatId, callback.getData()));
        } catch (Exception e) {
            e.printStackTrace();
            try {
                sendTextMessage(chatId, "Désolé, une erreur est survenue. Rien n'a été enregistré.");
            } catch (Exception ignored) {
            }
        }
    }

    /** Envoie la réponse du flux de crédit, avec les boutons Confirmer / Annuler si nécessaire. */
    private void sendReply(Long chatId, Reply reply) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId.toString());
        sendMessage.setText(reply.text());
        if (reply.hasButtons()) {
            sendMessage.setReplyMarkup(InlineKeyboardMarkup.builder()
                    .keyboardRow(List.of(
                            InlineKeyboardButton.builder()
                                    .text("✅ Confirmer")
                                    .callbackData("credit:confirm:" + reply.confirmDraftId())
                                    .build(),
                            InlineKeyboardButton.builder()
                                    .text("❌ Annuler")
                                    .callbackData("credit:cancel:" + reply.confirmDraftId())
                                    .build()))
                    .build());
        }
        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    public void sendTypingQuestion(Long chatId) {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(chatId.toString());
        sendChatAction.setAction(ActionType.TYPING);
        try {
            execute(sendChatAction);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    public void sendTextMessage(Long chatId, String text) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId.toString());
        sendMessage.setText(text);
        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getBotUsername() {
        return "Ebank23Bot";
    }

    @Override
    public String getBotToken() {
        return token;
    }
}
