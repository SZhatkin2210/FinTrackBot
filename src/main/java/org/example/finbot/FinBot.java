package org.example.finbot;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.TrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.List;
import java.util.function.Consumer;

@Component
@Slf4j
public class FinBot extends TelegramLongPollingBot {
    private final String token;
    private final String botName;

    private final TrackingService trackingService;

    @Autowired
    public FinBot(@Value("${bot.token}") String token,
                    @Value("${bot.name}") String botName,
                  TrackingService trackingService) {
        this.token = token;
        this.botName = botName;
        this.trackingService = trackingService;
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

        if(!update.hasMessage()) return;
        var message = update.getMessage();
        Long chatId = message.getChatId();
        String text = message.getText();
        String name = message.getFrom().getFirstName();

        if(text.equals("/start")){
            reply(chatId, trackingService.commandStart(update));
        }else if(text.equals("Статистика за сегодня")){
            reply(chatId, trackingService.getAllTransactionToDay(update));
        }else{
            reply(chatId, trackingService.commandAdd(update));
        }
    }

    private void reply(Long chatId, String text){
        try {
            execute(new SendMessage(chatId.toString(), text));
        }catch (Exception e){
            log.error("Error while sending reply to chat {}",chatId,e);
        }
    }
}
