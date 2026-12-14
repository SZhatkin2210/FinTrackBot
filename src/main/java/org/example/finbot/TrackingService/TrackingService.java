package org.example.finbot.TrackingService;

import org.example.finbot.GigaChatExpenseParser;
import org.example.finbot.TrackingService.Entityes.Transaction;
import org.example.finbot.TrackingService.Entityes.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.math.BigDecimal;

@Service
public class TrackingService {
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private GigaChatExpenseParser gigaChatExpenseParser;

    @Autowired
    public TrackingService(UserRepository userRepository,
                           TransactionRepository transactionRepository,
                           GigaChatExpenseParser gigaChatExpenseParser) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.gigaChatExpenseParser = gigaChatExpenseParser;
    }

    public String commandStart(Update update) {
        var message = update.getMessage();
        Long userId = message.getFrom().getId();

        if(userRepository.findById(userId).isPresent()){
            return "Вы уже зарегистрированы, ваш id = " +  userId;
        }else{
            User user = new User(
                    userId,
                    message.getFrom().getFirstName(),
                    message.getFrom().getUserName()
            );
            userRepository.save(user);
            return "Вы успешно зарегистрированы";
        }
    }

    public String commandAdd(Update update) {
        var message = update.getMessage();
        String text = message.getText();
        var result = gigaChatExpenseParser.parse(text);
        if(result.amount() <= 0){
            return "Я не понял, почему сумма меньше 0";
        }
        Long userId = message.getFrom().getId();
        if(!userRepository.findById(userId).isPresent()){
            User user = new User(
                    userId,
                    message.getFrom().getFirstName(),
                    message.getFrom().getUserName()
            );
            userRepository.save(user);
        }
        Transaction transaction = new Transaction(
                userId,
                BigDecimal.valueOf(result.amount()),
                Category.fromDisplayName(result.category())
        );
        transactionRepository.save(transaction);
        return "Трата " + result.amount() + " рублей успешно добавлена в категорию " + result.category();
    }
}
