package org.example.finbot.TrackingService;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.example.finbot.Parsers.ExpenseParserFacade;
import org.example.finbot.TrackingService.Entityes.ActiveMessageEntity;
import org.example.finbot.TrackingService.Entityes.Category;
import org.example.finbot.TrackingService.Entityes.Transaction;
import org.example.finbot.TrackingService.Entityes.User;
import org.example.finbot.TrackingService.Repositoryes.ActiveMessageRepository;
import org.example.finbot.TrackingService.Repositoryes.TransactionRepository;
import org.example.finbot.TrackingService.Repositoryes.UserRepository;
import org.example.finbot.UserSessionService.UserSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class TransactionService {
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private ExpenseParserFacade expenseParserFacade;
    private final UserSessionService userSessionService;
    private final ActiveMessageService activeMessageService;

    @Autowired
    public TransactionService(UserRepository userRepository,
                              TransactionRepository transactionRepository,
                              ExpenseParserFacade expenseParserFacade,
                              UserSessionService userSessionService,
                              ActiveMessageService activeMessageService) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.expenseParserFacade = expenseParserFacade;
        this.userSessionService = userSessionService;
        this.activeMessageService = activeMessageService;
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
    public ProccesResult regexProcces(Update update) {
        var message = update.getMessage();
        String text = message.getText();
        Long userId = message.getFrom().getId();
        Integer messageId = message.getMessageId();

        var result = expenseParserFacade.tryRegexParse(text);
        if(result != null){
            Transaction transaction = saveTransaction(userId, result, messageId);
            return ProccesResult.success(transaction.getId(), result);
        }

        return ProccesResult.failed();
    }

    @Transactional
    @Async("telegramExecutor")
    public CompletableFuture<ProccesResult> llmProcces(Update update) {
        var message = update.getMessage();
        String text = message.getText();
        Long userId = message.getFrom().getId();
        Integer messageId = message.getMessageId();

        var result = expenseParserFacade.tryLlmParse(text);
        if(result != null){
            Transaction transaction = saveTransaction(userId, result, messageId);
            return CompletableFuture.completedFuture(ProccesResult.success(transaction.getId(), result));
        }

        return CompletableFuture.completedFuture(ProccesResult.failed());
    }

    private Transaction saveTransaction(Long userId, ExpenseParserFacade.ParseResult result, Integer messageId) {
        userRepository.findOrCreateByTelegramId(userId);
        Transaction transaction = transactionRepository.save(
                new Transaction(userId, result.amount(), result.category())
        );
        String key = userId + "_" + (messageId + 1);
        userSessionService.addTransaction(key, transaction.getId());
        return transaction;
    }

    public String getAllTransactionToDay(Update update) {
        var message = update.getMessage();
        Long userId = message.getFrom().getId();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDay = now.toLocalDate().atStartOfDay();
        LocalDateTime endDay = startDay.plusDays(1);

        Map<String, int[]> map = getTransactionsByDate(userId, startDay, endDay);

        if (map.isEmpty()) {
            return "Сегодня у вас еще не было транзакций";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("📅 Сегодня\n");
        sb.append("━━━━━━━━━━━━━━━\n");

        map.entrySet().stream()
                .sorted(Map.Entry.<String, int[]>comparingByValue((a, b) -> Integer.compare(b[0], a[0])))
                .forEach(entry -> {
                    Category category = Category.fromDisplayName(entry.getKey());
                    String emoji = category != null ? category.getEmoji() : "💸";
                    int sum = entry.getValue()[0];
                    int count = entry.getValue()[1];

                    sb.append(emoji).append(" ").append(entry.getKey())
                            .append(": ").append(sum).append(" ₽")
                            .append(" (").append(count).append(" шт.)\n");
                });

// Считаем итоги отдельно (без лямбды)
        int totalSum = map.values().stream().mapToInt(arr -> arr[0]).sum();
        int totalCount = map.values().stream().mapToInt(arr -> arr[1]).sum();

        sb.append("━━━━━━━━━━━━━━━\n");
        sb.append("💰 Итого: ").append(totalSum).append(" ₽ (").append(totalCount).append(" транзакций)");
        return sb.toString();
    }

    public String getAllTransactionToMonth(Update update) {
        var message = update.getMessage();
        Long userId = message.getFrom().getId();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startMonth = now.withDayOfMonth(1).toLocalDate().atStartOfDay();
        LocalDateTime endMonth = now;

        Map<String, int[]> map = getTransactionsByDate(userId, startMonth, endMonth);
        if (map.isEmpty()) {
            return "В этом месяце у вас еще не было транзакций";
        }
        int sum = map.values().stream().map(e -> e[0]).mapToInt(Integer::intValue).sum();

        StringBuilder sb = new StringBuilder();
        sb.append("📅 Статистика за ").append(now.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, new Locale("ru"))).append("\n");
        sb.append("━━━━━━━━━━━━━━━━━━\n");

        map.entrySet().stream()

                .sorted(Map.Entry.<String, int[]>comparingByValue((a, b) -> Integer.compare(b[0], a[0])))
                .forEach(entry -> {
                    int percent = Math.round((float) entry.getValue()[0] / sum * 100);
                    Category category = Category.fromDisplayName(entry.getKey());
                    String emoji = category != null ? category.getEmoji() : "💸";
                    int filled = (percent + 5) / 10;  // округление вверх, 10 блоков
                    int empty = 10 - filled;
                    String bars = "\uD83D\uDFE9".repeat(filled) + "⬜".repeat(empty);

                    sb.append(emoji).append(" ").append(entry.getKey())
                            .append(": ").append(entry.getValue()[0]).append(" ₽")
                            .append(" (").append(percent).append("%)\n")
                            .append("   ").append(bars).append("\n");
                });

        sb.append("━━━━━━━━━━━━━━━━━━\n");
        sb.append("💰 Итого: ").append(sum).append(" ₽\n");
        sb.append("🧾 Категорий: ").append(map.size());
        return sb.toString();
    }

    public Map<String, int[]> getTransactionsByDate(Long userId, LocalDateTime startDate, LocalDateTime endDate) {
        List<Transaction> transactionList = transactionRepository.findByUserIdInToDay(
                userId, startDate, endDate
        );
        Map<String, int[]> map = new HashMap<>();

        for (Transaction transaction : transactionList) {
            String category = transaction.getCategory().getDisplayName();
            int amount = transaction.getAmount().intValue();

            int[] current = map.getOrDefault(category, new int[]{0, 0});
            current[0] += amount;  // сумма
            current[1]++;          // количество
            map.put(category, current);
        }
        return map;
    }

    public boolean deleteTransaction(Long userId, Integer messageId){
        String key = userId + "_" + messageId;
        Long transactionId = userSessionService.getTransactionId(key);

        if (transactionId == null) {
            log.error("Not found transaction for key: " + key);
            return false;
        }

        transactionRepository.deleteById(transactionId);

        userSessionService.clearTransaction(key);
        log.info("Deleted transaction for key: " + key);
        return true;
    }

    public int updateTransactionCategory(Long userId, Integer messageId, String categoryName) {
        String key = userId + "_" + messageId;
        Long transactionId = userSessionService.getTransactionId(key);

        if (transactionId == null) {
            log.error("Not found transaction for key: " + key);
            return -1;
        }

        Optional<Transaction> transaction = transactionRepository.findById(transactionId);
        if (transaction.isEmpty()) {
            log.error("Not found transaction for key: " + key);
            return -1;
        }

        Transaction transactionToUpdate = transaction.get();
        transactionToUpdate.setCategory(Category.valueOf(categoryName));
        transactionRepository.save(transactionToUpdate);

        log.info("Updated transaction {} category to {} for user {}",
                transactionId, categoryName, userId);
        return transactionToUpdate.getAmount().intValue();
    }
}
