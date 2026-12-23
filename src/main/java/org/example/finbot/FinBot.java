package org.example.finbot;

import lombok.extern.slf4j.Slf4j;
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
public class FinBot extends TelegramLongPollingBot {
    private final String token;
    private final String botName;

    private final TransactionService transactionService;
    private final ButtonCreator buttonCreator;
    private final TelegramService telegramService;

    @Autowired
    public FinBot(@Value("${bot.token}") String token,
                  @Value("${bot.name}") String botName,
                  TransactionService trackingService,
                  ButtonCreator buttonCreator,
                  TelegramService telegramService) {
        this.token = token;
        this.botName = botName;
        this.transactionService = trackingService;
        this.buttonCreator = buttonCreator;
        this.telegramService = telegramService;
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
        String text = message.getText();

        if(text.startsWith("/")){
            handleCommand(chatId, text, update);
        }

        Message sent = null;
        ProccesResult resultRegex = transactionService.regexProcces(update);
        if(resultRegex.isSuccess()){
            SendMessage sendMessage = telegramService.createExpenseMessage(
                    chatId,
                    resultRegex.getAmount(),
                    resultRegex.getCategory(),
                    resultRegex.getSource());
            executeSilent(sendMessage);
        }else{
            SendMessage waitingMessage = telegramService.createWaitingMessage(chatId);
            sent = executeSilent(waitingMessage);
        }

        if(sent != null){
            Integer waitingMessageId = sent.getMessageId();

            transactionService.llmProcces(update)
                    .thenAccept(result -> {
                        EditMessageText editMessage;
                        if(!result.isSuccess()){
                             editMessage = telegramService.createUnknownMessage(
                                     chatId,
                                     waitingMessageId
                             );
                        }else{
                            String responseText = String.format(
                                    "🤖 Трата %s ₽ в категории «%s»",
                                    result.getAmount(), result.getCategory().getDisplayName());

                            editMessage = telegramService.createEditMessage(
                                    chatId,
                                    waitingMessageId,
                                    responseText,
                                    buttonCreator.createModifierButtons()
                            );
                        }

                        executeSilent(editMessage);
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
                            transactionService.deleteTransaction(userId, chatId));
                    executeSilent(message);
                break;
            }
            case "changeCategory": {
                EditMessageText message = telegramService.createCategorySelectionMessage(chatId, messageId);
                executeSilent(message);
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
                            transactionService.updateTransactionCategory(userId, categoryName));
                    executeSilent(message);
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
        String response = switch (text) {
            case "/start" -> transactionService.commandStart(update);
            case "/today", "/stats" -> transactionService.getAllTransactionToDay(update);
            case "/help" -> getHelpMessage();
            default -> "Неизвестная команда. Доступные: /start, /today, /help";
        };
        executeSilent(new SendMessage(chatId.toString(), response));
    }

    /**
     * Безопасный execute — логирует ошибку, но не падает.
     */
    private Message executeSilent(SendMessage msg) {
        try {
            return execute(msg);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}", msg.getChatId(), e);
            return null;
        }
    }

    private EditMessageText executeSilent(EditMessageText msg) {
        try {
            return (EditMessageText) execute(msg);
        } catch (TelegramApiException e) {
            log.error("Failed to edit message in chat {}", msg.getChatId(), e);
            return null;
        }
    }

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
                /stats — статистика
                /help — эта справка
                """;
    }
}