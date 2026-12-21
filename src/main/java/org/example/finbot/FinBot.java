package org.example.finbot;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Entityes.Category;
import org.example.finbot.TrackingService.TrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;
import java.util.function.Consumer;

@Component
@Slf4j
public class FinBot extends TelegramLongPollingBot {
    private final String token;
    private final String botName;

    private final TrackingService trackingService;
    private final ButtonCreator buttonCreator;

    @Autowired
    public FinBot(@Value("${bot.token}") String token,
                    @Value("${bot.name}") String botName,
                  TrackingService trackingService,
                  ButtonCreator buttonCreator) {
        this.token = token;
        this.botName = botName;
        this.trackingService = trackingService;
        this.buttonCreator = buttonCreator;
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

        if(update.hasCallbackQuery()){
            handleUpdateQuery(update);
            return;
        }
        if(!update.hasMessage()) return;
        var message = update.getMessage();
        Long chatId = message.getChatId();
        String text = message.getText();
        String name = message.getFrom().getFirstName();

        String response = null;
        if(text.equals("/start")){
            response = trackingService.commandStart(update);
        }else if(text.equals("Статистика за сегодня")){
            response = trackingService.getAllTransactionToDay(update);
        }else{
            response = trackingService.commandAdd(update);
        }

        sendMessageWithButtons(chatId, response, buttonCreator.createModifierButtons());
    }

    private void reply(Long chatId, String text){
        try {
            execute(new SendMessage(chatId.toString(), text));
        }catch (Exception e){
            log.error("Error while sending reply to chat {}",chatId,e);
        }
    }

    private void sendMessageWithButtons(Long chatId, String text, InlineKeyboardMarkup keyboard){
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        sendMessage.setText(text);
        sendMessage.setReplyMarkup(keyboard);
        try {
            execute(sendMessage);
        }catch (Exception e){
            log.error("Error while sending reply to chat {}",chatId,e);
        }
    }

    private void editMessage(Long chatId, String text, Integer messageId, InlineKeyboardMarkup keyboard){
        EditMessageText editMessage = new EditMessageText();
        editMessage.setChatId(chatId);
        editMessage.setText(text);
        editMessage.setMessageId(messageId);

        if(keyboard != null){
            editMessage.setReplyMarkup(keyboard);
        }
        try {
            execute(editMessage);
        }catch (Exception e){
            log.error("Error while sending reply to chat {}",chatId,e);
        }
    }

    private void handleUpdateQuery(Update update){
        var callback = update.getCallbackQuery();
        Long userId = callback.getFrom().getId();
        Long chatId = callback.getMessage().getChatId();
        Integer messageId = callback.getMessage().getMessageId();
        String data = callback.getData();

        switch (data){
            case "cancel": {
                // Логика отмены транзакции
                if(trackingService.deleteTransaction(userId,chatId)){
                    String response = "❌ Последняя трата отменена";
                    editMessage(chatId, response, messageId, null);
                }
                break;
            }
            case "changeCategory": {
                String response = "Выбери новую категорию:";
                InlineKeyboardMarkup keyboard = buttonCreator.createAllCategoriesButtons();
                editMessage(chatId, response, messageId, keyboard);
                break;
            }
            default: {
                if(data.startsWith("Category: ")){
                    String categoryName = data.split("Category: ")[1];
                    Category category = Category.valueOf(categoryName);
                    log.info("Changing category {} to {}", categoryName, category);
                    // Логика замены категории
                    if (trackingService.updateTransactionCategory(userId, categoryName)){
                        String response = "✅ Категория изменена на «\"" + category.getDisplayName() + "\"";
                        editMessage(chatId, response, messageId, null);
                    }
                }
                break;
            }
        }

        try {
            AnswerCallbackQuery answer = new AnswerCallbackQuery();
            answer.setCallbackQueryId(callback.getId());
            execute(answer);
        }catch (TelegramApiException e){
            log.error("Error while sending reply to chat {}",chatId);
        }
    }
}
