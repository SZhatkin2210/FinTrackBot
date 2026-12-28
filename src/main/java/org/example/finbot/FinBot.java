package org.example.finbot;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.ActiveMessageService;
import org.example.finbot.TrackingService.Entityes.Category;
import org.example.finbot.TrackingService.ProccesResult;
import org.example.finbot.TrackingService.TelegramService;
import org.example.finbot.TrackingService.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Component
@Slf4j
public class FinBot extends TelegramLongPollingBot implements MessageSender{
    private final String token;
    private final String botName;

    private final TransactionService transactionService;
    private final ButtonCreator buttonCreator;
    private final TelegramService telegramService;
    private final ActiveMessageService activeMessageService;

    @Autowired
    public FinBot(@Value("${bot.token}") String token,
                  @Value("${bot.name}") String botName,
                  TransactionService trackingService,
                  ButtonCreator buttonCreator,
                  TelegramService telegramService,
                  ActiveMessageService activeMessageService) {
        this.token = token;
        this.botName = botName;
        this.transactionService = trackingService;
        this.buttonCreator = buttonCreator;
        this.telegramService = telegramService;
        this.activeMessageService = activeMessageService;
        log.info("FinBot initiated");
    }

    @Override
    public String getBotUsername() {
        return botName;
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public void onUpdateReceived(Update update) {
        log.info("Received update {}", update);

        if (update.hasCallbackQuery()) {
            handleUpdateQuery(update);
            return;
        }

        if (!update.hasMessage()) return;

        var message = update.getMessage();
        Long chatId = message.getChatId();
        Long userId = message.getFrom().getId();
        String text = message.getText();

        if (text == null) return;

        if (text.startsWith("/")) {
            handleCommand(chatId, text, update);
            return;  // ← ВАЖНО: выход после команды
        }

        // === Regex (синхронно) ===
        ProccesResult resultRegex = transactionService.regexProcces(update);
        if (resultRegex.isSuccess()) {
            SendMessage sendMessage = telegramService.createExpenseMessage(
                    chatId,
                    resultRegex.getAmount(),
                    resultRegex.getCategory(),
                    resultRegex.getSource()
            );
            Message sent = sendMessage(sendMessage);

            // Создаём ActiveMessageEntity после успешной отправки
            if (sent != null) {
                activeMessageService.createActiveMessage(
                        userId,
                        resultRegex.getTransactionId(),
                        chatId,
                        sent.getMessageId(),
                        sendMessage.getText()
                );
            }
            return;  // ← выход, LLM не нужен
        }

        // === LLM (асинхронно) ===
        SendMessage waitingMessage = telegramService.createWaitingMessage(chatId);
        Message sent = sendMessage(waitingMessage);

        if (sent != null) {
            final Integer waitingMessageId = sent.getMessageId();  // ← final для лямбды

            transactionService.llmProcces(update)
                    .thenAccept(result -> {
                        EditMessageText editMessage;
                        if (!result.isSuccess()) {
                            editMessage = telegramService.createUnknownMessage(
                                    chatId, waitingMessageId
                            );
                            sendMessage(editMessage);
                        } else {
                            String responseText = String.format(
                                    "🤖 Трата %s ₽ в категории «%s»",
                                    result.getAmount(), result.getCategory().getDisplayName()
                            );

                            editMessage = telegramService.createEditMessage(
                                    chatId,
                                    waitingMessageId,
                                    responseText,
                                    buttonCreator.createModifierButtons()
                            );
                            Message edited = sendMessage(editMessage);

                            // Создаём ActiveMessageEntity после успешного редактирования
                            if (edited != null) {

                                activeMessageService.createActiveMessage(
                                        userId,
                                        result.getTransactionId(),
                                        chatId,
                                        edited.getMessageId(),
                                        responseText
                                );
                            }
                        }
                    })
                    .exceptionally(e -> {
                        log.error("Async LLM error", e);
                        EditMessageText errorMsg = telegramService.createEditMessage(
                                chatId, waitingMessageId,
                                "⚠️ Ошибка обработки. Попробуй ещё раз.", null
                        );
                        sendMessage(errorMsg);
                        return null;
                    });
        }
    }

    private void handleUpdateQuery(Update update) {
        var callback = update.getCallbackQuery();
        Long userId = callback.getFrom().getId();
        Long chatId = callback.getMessage().getChatId();
        Integer messageId = callback.getMessage().getMessageId();
        String data = callback.getData();

        switch (data) {
            case "cancel": {
                // Логика отмены транзакции
                    EditMessageText message = telegramService.createCancelResultMessage(
                            chatId,
                            messageId,
                            transactionService.deleteTransaction(userId, messageId));
                sendMessage(message);
                break;
            }
            case "changeCategory": {
                EditMessageText message = telegramService.createCategorySelectionMessage(chatId, messageId);
                sendMessage(message);
                break;
            }
            default: {
                if (data.startsWith("Category: ")) {
                    String categoryName = data.split("Category: ")[1];
                    Category category = Category.valueOf(categoryName);
                    log.info("Changing category {} to {}", categoryName, category);
                    EditMessageText message = telegramService.createCategoryChangedMessage(
                            chatId,
                            messageId,
                            category,
                            transactionService.updateTransactionCategory(userId, messageId, categoryName));
                    sendMessage(message);
                }
                break;
            }
        }

        try {
            AnswerCallbackQuery answer = new AnswerCallbackQuery();
            answer.setCallbackQueryId(callback.getId());
            execute(answer);
        } catch (TelegramApiException e) {
            log.error("Error while sending reply to chat {}", chatId);
        }
    }

    private void handleCommand(Long chatId, String text, Update update) {
        SendMessage message = switch (text) {
            case "/start" -> telegramService.createMessage(
                    chatId,
                    transactionService.commandStart(update));
            case "/today" -> telegramService.createStatsToDay(
                    chatId,
                    transactionService.getAllTransactionToDay(update));
            case "/tomonth" -> telegramService.createMessage(
                    chatId,
                    transactionService.getAllTransactionToMonth(update)
            );
            case "/help" -> telegramService.createMessage(chatId, getHelpMessage());
            default -> telegramService.createMessage(
                    chatId,
                    "Неизвестная команда. Доступные: /start, /today, /help");
        };
        sendMessage(message);
    }

    /**
     * Безопасный execute — логирует ошибку, но не падает.
     */

    private String getHelpMessage() {
        return """
                📖 Помощь по боту
                
                Просто напиши трату в свободной форме:
                • "хлеб 150"
                • "такси 300 рублей"
                • "купил кофе 450"
                
                Команды:
                /start — регистрация
                /today — траты за сегодня
                /tomonth — статистика за месяц
                /help — эта справка
                """;
    }

    @Override
    public Message sendMessage(SendMessage msg) {
        try {
            return execute(msg);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}", msg.getChatId(), e);
            return null;
        }
    }

    @Override
    public Message sendMessage(EditMessageText msg) {
        try {
            return (Message) execute(msg);  // ← каст обязателен для EditMessageText
        } catch (TelegramApiException e) {
            log.error("Failed to edit message in chat {}", msg.getChatId(), e);
            return null;
        }
    }
}