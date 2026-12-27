package org.example.finbot.TrackingService;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.MessageSender;
import org.example.finbot.TrackingService.Entityes.ActiveMessageEntity;
import org.example.finbot.TrackingService.Repositoryes.ActiveMessageRepository;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Message;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class ActiveMessageService {
    private final ActiveMessageRepository activeMessageRepository;

    public ActiveMessageService(
            ActiveMessageRepository activeMessageRepository) {
        this.activeMessageRepository = activeMessageRepository;
    }

    public List<ActiveMessageEntity> expire(LocalDateTime now) {
        List<ActiveMessageEntity> expired = activeMessageRepository.findAllByExpiresAtBefore(now);
        return expired;
    }

    public void createActiveMessage(
            Long userId,
            Long transactionId,
            Long chatId,
            Integer messageId,
            String text
    ){
        ActiveMessageEntity activeMessageEntity = new ActiveMessageEntity(
                text,
                messageId,
                userId,
                transactionId,
                LocalDateTime.now().plusHours(5)
        );
        activeMessageRepository.save(activeMessageEntity);
    }

    public ActiveMessageEntity getActiveMessage(
            Long userId,
            Integer messageId){
        return activeMessageRepository.findByUserIdAndMessageId(userId, messageId);
    }

    public void deleteActiveMessage(ActiveMessageEntity activeMessage){
        activeMessageRepository.delete(activeMessage);
    }

}
