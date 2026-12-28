package org.example.finbot.TrackingService.Repositoryes;

import org.example.finbot.TrackingService.Entityes.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    public User findOrCreateByTelegramId(Long telegramId);
}
