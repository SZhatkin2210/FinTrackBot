package org.example.finbot.TrackingService;

import jakarta.transaction.Transactional;
import org.example.finbot.Parsers.ExpenseParserFacade;
import org.example.finbot.Parsers.GigaChatExpenseParser;
import org.example.finbot.TrackingService.Entityes.Transaction;
import org.example.finbot.TrackingService.Entityes.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrackingService {
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private ExpenseParserFacade expenseParserFacade;

    @Autowired
    public TrackingService(UserRepository userRepository,
                           TransactionRepository transactionRepository,
                           ExpenseParserFacade expenseParserFacade) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.expenseParserFacade = expenseParserFacade;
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

    @Transactional
    public String commandAdd(Update update) {
        var message = update.getMessage();
        String text = message.getText();
        var result = expenseParserFacade.parse(text);
        if(result == null){
            return "Я тебя не понял" + "\n" + "Попробуй ввести более понятное сообщение" +
                    "\n" + "Например \"Магазин 500\"";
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
                result.amount(),
                result.category()
        );
        transactionRepository.save(transaction);
        String parseType = result.source() == ExpenseParserFacade.Source.REGEX ? "⚡" : "🤖";
        return "Трата " + result.amount() + " рублей успешно добавлена в категорию " + result.category().getDisplayName() +
                "\n" + parseType;
    }

    public String getAllTransactionToDay(Update update) {
        var message = update.getMessage();
        Long userId = message.getFrom().getId();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDay = now.toLocalDate().atStartOfDay();
        LocalDateTime endDay = startDay.plusDays(1);

        List<Transaction> transactionList = transactionRepository.findByUserIdInToDay(
                userId, startDay, endDay
        );

        Map<String, Integer> map = new HashMap<>();

        for(Transaction transaction : transactionList){
            map.merge(transaction.getCategory().getDisplayName(), transaction.getAmount().intValue(), Integer::sum);
        }

        String start = "Ваши траты по категориям за сегодня: " + "\n" ;
        StringBuilder sb = new StringBuilder();
        sb.append(start);
        map.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(entry -> sb.append(entry.getKey() + ": " + entry.getValue() + "\n"));

        return sb.toString();
    }
}
