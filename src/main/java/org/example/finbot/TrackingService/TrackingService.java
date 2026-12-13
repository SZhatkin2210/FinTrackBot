package org.example.finbot.TrackingService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Update;

@Service
public class TrackingService {
    private final TrackingRepository trackingRepository;

    @Autowired
    public TrackingService(TrackingRepository trackingRepository) {
        this.trackingRepository = trackingRepository;
    }

    public String commandStart(Update update) {
        var message = update.getMessage();
        Long userId = message.getFrom().getId();

        if(trackingRepository.findById(userId).isPresent()){
            return "Вы уже зарегистрированы, ваш id = " +  userId;
        }else{
            User user = new User(
                    userId,
                    message.getFrom().getFirstName(),
                    message.getFrom().getUserName()
            );
            trackingRepository.save(user);
            return "Вы успешно зарегистрированы";
        }
    }
}
