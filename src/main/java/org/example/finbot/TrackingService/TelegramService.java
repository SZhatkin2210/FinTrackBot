package org.example.finbot.TrackingService;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.ButtonCreator;
import org.example.finbot.Parsers.ExpenseParserFacade;
import org.example.finbot.TrackingService.Entityes.Category;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import java.math.BigDecimal;

@Slf4j
@Service
public class TelegramService {

    private final ButtonCreator buttonCreator;

    public TelegramService(ButtonCreator buttonCreator) {
        this.buttonCreator = buttonCreator;
    }

    public SendMessage createExpenseMessage(Long chatId,
                                            BigDecimal amount,
                                            Category category,
                                            ExpenseParserFacade.Source source) {
        String badge = source == ExpenseParserFacade.Source.REGEX ? "⚡" : "🤖";
        String text = String.format(
                "%s Готово!\n\n" +
                        "💰 %s ₽\n" +
                        "📂 %s\n\n",
                badge.equals("⚡") ? "⚡️" : "🤖", amount, category.getDisplayName()
        );

        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText(text);
        msg.setReplyMarkup(buttonCreator.createModifierButtons());
        return msg;
    }

    public SendMessage createWaitingMessage(Long chatId) {
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText("⏳ Данные приняты, обрабатываю...");
        return msg;
    }

    public SendMessage createUnknownMessage(Long chatId) {
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText("🤔 Не смог распознать трату.\nПопробуй: «Магазин 500»");
        return msg;
    }

    public SendMessage createStatsToDay(Long chatId, String text) {
        SendMessage msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText(text);
        return msg;
    }

    public SendMessage createMessage(Long chatId, String text) {
        SendMessage  msg = new SendMessage();
        msg.setChatId(chatId);
        msg.setText(text);
        return msg;
    }

    /**
     * Сообщение для редактирования (ответ на callback).
     */
    public EditMessageText createEditMessage(Long chatId,
                                             Integer messageId,
                                             String text,
                                             InlineKeyboardMarkup keyboard) {
        EditMessageText msg = new EditMessageText();
        msg.setChatId(chatId);
        msg.setMessageId(messageId);
        msg.setText(text);
        if (keyboard != null) {
            msg.setReplyMarkup(keyboard);
        }
        return msg;
    }

    public EditMessageText createUnknownMessage(Long chatId,
                                             Integer messageId){
        EditMessageText msg = new EditMessageText();
        msg.setChatId(chatId);
        msg.setMessageId(messageId);
        msg.setText("\uD83E\uDD14 Не смог распознать трату. Попробуй: «Магазин 500»");
        return msg;
    }


    /**
     * Сообщение "выбери категорию" с кнопками.
     */
    public EditMessageText createCategorySelectionMessage(Long chatId, Integer messageId) {
        return createEditMessage(chatId, messageId,
                "📂 Выбери новую категорию:",
                buttonCreator.createAllCategoriesButtons());
    }

    /**
     * Сообщение об отмене траты.
     */
    public EditMessageText createCancelResultMessage(Long chatId,
                                                     Integer messageId,
                                                     boolean success) {
        String text = success
                ? "❌ Последняя трата отменена"
                : "⚠️ Не удалось найти последнюю трату";
        return createEditMessage(chatId, messageId, text, null);
    }

    /**
     * Сообщение об изменении категории.
     */
    public EditMessageText createCategoryChangedMessage(Long chatId,
                                                        Integer messageId,
                                                        Category category,
                                                        int amount) {
        String text;
        if(amount != -1){
            text = String.format(
                    "Готово!\n\n" +
                            "💰 %s ₽\n" +
                            "📂 %s\n\n",
                    amount, category.getDisplayName()
            );
        }else{
            text = "⚠️ Не удалось изменить категорию";
        }

        return createEditMessage(chatId, messageId, text, buttonCreator.createModifierButtons());
    }

    // === УТИЛИТЫ ===

    /**
     * Извлечь messageId из отправленного сообщения.
     */
    public Integer extractMessageId(org.telegram.telegrambots.meta.api.objects.Message message) {
        return message != null ? message.getMessageId() : null;
    }
}