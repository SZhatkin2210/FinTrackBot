package org.example.finbot;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.ActiveMessageService;
import org.example.finbot.TrackingService.Entityes.ActiveMessageEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class Worker {
    private final ActiveMessageService activeMessageService;
    private final MessageSender messageSender;

    public Worker(ActiveMessageService activeMessageService,
                  MessageSender messageSender) {
        this.activeMessageService = activeMessageService;
        this.messageSender = messageSender;
    }

        @Scheduled(fixedRate = 5 * 60 * 1000, initialDelay = 5 * 60 * 1000)
        @Transactional
        public void cleanExpiredMessages() {
            log.info("🧹 Запуск проверки протухших сообщений...");

            List<ActiveMessageEntity> expired = activeMessageService.expire(LocalDateTime.now());

            if (expired.isEmpty()) {
                log.info("Протухших сообщений не найдено");
                return;
            }

            log.info("Найдено {} протухших сообщений", expired.size());
            int cleaned = 0;
            int errors = 0;

            for (ActiveMessageEntity entity : expired) {
                try {
                    EditMessageText editMsg = new EditMessageText();
                    editMsg.setChatId(entity.getUserId());
                    editMsg.setMessageId(entity.getMessageId());
                    editMsg.setText(entity.getText());
                    // replyMarkup не установлен → кнопки исчезнут

                    messageSender.sendMessage(editMsg);
                    activeMessageService.deleteActiveMessage(entity);
                    cleaned++;

                } catch (Exception e) {
                    errors++;
                    log.error("Ошибка при обработке messageId={}", entity.getMessageId(), e);
                    activeMessageService.deleteActiveMessage(entity);  // удаляем даже при ошибке
                }
            }

            log.info("🧹 Обработано: удалено {}, ошибок {}", cleaned, errors);
        }
    }

