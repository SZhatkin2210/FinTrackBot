package org.example.finbot.Configs;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.FinBot;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import jakarta.annotation.PostConstruct;

@Slf4j
@Configuration
public class BotConfig {

    private final FinBot finBot;

    public BotConfig(FinBot finBot) {
        this.finBot = finBot;
    }

    @PostConstruct
    public void init() {
        try {
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
            botsApi.registerBot(finBot);
            log.info("Bot {} registered successfully", finBot.getBotUsername());
        } catch (TelegramApiException e) {
            log.error("Failed to register bot", e);
        }
    }
}