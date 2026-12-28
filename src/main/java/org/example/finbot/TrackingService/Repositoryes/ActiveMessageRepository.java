package org.example.finbot.TrackingService.Repositoryes;

import org.example.finbot.TrackingService.Entityes.ActiveMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ActiveMessageRepository extends JpaRepository<ActiveMessageEntity, Long> {
    public List<ActiveMessageEntity> findAllByExpiresAtBefore(LocalDateTime now);

    public ActiveMessageEntity findByUserIdAndMessageId(Long chatId, Integer messageId);
}
