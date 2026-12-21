package org.example.finbot.Parsers;


import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Entityes.Category;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class RegexExpenseParser {

    // Паттерн для поиска суммы: число с возможной валютой
    // Примеры: 300, 300р, 1500 руб, 2200.50, 500₽, 1000 рублей
    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(\\d+[.,]?\\d*)\\s*(?:р|руб|₽|rub|коп|k)?",
            Pattern.CASE_INSENSITIVE
    );

    // Ключевые слова → категории
    private static final Map<String, Category> KEYWORD_MAP = Map.ofEntries(
            // Еда
            Map.entry("хлеб", Category.FOOD),
            Map.entry("молоко", Category.FOOD),
            Map.entry("сыр", Category.FOOD),
            Map.entry("мясо", Category.FOOD),
            Map.entry("колбаса", Category.FOOD),
            Map.entry("яблоко", Category.FOOD),
            Map.entry("кофе", Category.FOOD),
            Map.entry("чай", Category.FOOD),
            Map.entry("вода", Category.FOOD),
            Map.entry("еда", Category.FOOD),
            Map.entry("продукт", Category.FOOD),
            Map.entry("магнит", Category.FOOD),
            Map.entry("пятерочка", Category.FOOD),
            Map.entry("перекресток", Category.FOOD),
            Map.entry("вкусвилл", Category.FOOD),
            Map.entry("ашан", Category.FOOD),
            Map.entry("лента", Category.FOOD),
            Map.entry("ресторан", Category.FOOD),
            Map.entry("кафе", Category.FOOD),
            Map.entry("пицца", Category.FOOD),
            Map.entry("суши", Category.FOOD),
            Map.entry("бургер", Category.FOOD),
            Map.entry("макдональдс", Category.FOOD),
            Map.entry("вкусно", Category.FOOD),

            // Транспорт
            Map.entry("такси", Category.TRANSPORT),
            Map.entry("бензин", Category.TRANSPORT),
            Map.entry("топливо", Category.TRANSPORT),
            Map.entry("метро", Category.TRANSPORT),
            Map.entry("автобус", Category.TRANSPORT),
            Map.entry("трамвай", Category.TRANSPORT),
            Map.entry("троллейбус", Category.TRANSPORT),
            Map.entry("uber", Category.TRANSPORT),
            Map.entry("яндекс", Category.TRANSPORT),
            Map.entry("заправка", Category.TRANSPORT),
            Map.entry("парковка", Category.TRANSPORT),
            Map.entry("билет", Category.TRANSPORT),

            // Развлечения
            Map.entry("кино", Category.ENTERTAINMENT),
            Map.entry("фильм", Category.ENTERTAINMENT),
            Map.entry("бар", Category.ENTERTAINMENT),
            Map.entry("клуб", Category.ENTERTAINMENT),
            Map.entry("концерт", Category.ENTERTAINMENT),
            Map.entry("игра", Category.ENTERTAINMENT),
            Map.entry("steam", Category.ENTERTAINMENT),
            Map.entry("playstation", Category.ENTERTAINMENT),

            // Здоровье
            Map.entry("аптека", Category.HEALTH),
            Map.entry("лекарств", Category.HEALTH),
            Map.entry("врач", Category.HEALTH),
            Map.entry("больниц", Category.HEALTH),
            Map.entry("стоматолог", Category.HEALTH),
            Map.entry("фитнес", Category.HEALTH),
            Map.entry("спортзал", Category.HEALTH),
            Map.entry("тренировк", Category.HEALTH),

            // Одежда
            Map.entry("одежд", Category.CLOTHES),
            Map.entry("обувь", Category.CLOTHES),
            Map.entry("футболк", Category.CLOTHES),
            Map.entry("джинс", Category.CLOTHES),
            Map.entry("zara", Category.CLOTHES),
            Map.entry("hm", Category.CLOTHES),
            Map.entry("uniqlo", Category.CLOTHES),

            // Дом
            Map.entry("аренд", Category.HOME),
            Map.entry("коммуналк", Category.HOME),
            Map.entry("электричеств", Category.HOME),
            Map.entry("интернет", Category.HOME),
            Map.entry("мебель", Category.HOME),
            Map.entry("ремонт", Category.HOME),
            Map.entry("уборк", Category.HOME),
            Map.entry("подгузник", Category.HOME),
            Map.entry("салфетк", Category.HOME),
            Map.entry("шампунь", Category.HOME),
            Map.entry("мыло", Category.HOME),
            Map.entry("порошок", Category.HOME),

            // Подписки
            Map.entry("netflix", Category.SUBSCRIPTIONS),
            Map.entry("spotify", Category.SUBSCRIPTIONS),
            Map.entry("youtube", Category.SUBSCRIPTIONS),
            Map.entry("плюс", Category.SUBSCRIPTIONS),
            Map.entry("подписк", Category.SUBSCRIPTIONS),
            Map.entry("музык", Category.SUBSCRIPTIONS),
            Map.entry("кинопоиск", Category.SUBSCRIPTIONS),
            Map.entry("ivi", Category.SUBSCRIPTIONS),
            Map.entry("окко", Category.SUBSCRIPTIONS),

            // Образование
            Map.entry("книг", Category.EDUCATION),
            Map.entry("курс", Category.EDUCATION),
            Map.entry("обучени", Category.EDUCATION),
            Map.entry("университет", Category.EDUCATION),
            Map.entry("школа", Category.EDUCATION)
    );

    /**
     * Пытается распарсить текст без LLM.
     * @return результат если понял, null если не справился
     */
    public SimpleResult tryParse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        String lower =  text.toLowerCase().trim();

       BigDecimal amount = getAmount(text);
        if (amount == null) {
            return null;
        }

        // 2. Ищем категорию по ключевым словам
        Category category = findCategory(lower);

        log.debug("SimpleParser matched: amount={}, category={}", amount, category);
        return new SimpleResult(amount, category);
    }

    private BigDecimal parseAmount(String amountStr) {
        // Заменяем запятую на точку для парсинга
        String normalized = amountStr.replace(',', '.');
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private Category findCategory(String text) {
        // Ищем самое длинное совпадение (чтобы "пятерочка" не матчилось как "пять")
        String bestMatch = null;
        Category bestCategory = null;

        for (Map.Entry<String, Category> entry : KEYWORD_MAP.entrySet()) {
            String keyword = entry.getKey();
            if (text.contains(keyword)) {
                if (bestMatch == null || keyword.length() > bestMatch.length()) {
                    bestMatch = keyword;
                    bestCategory = entry.getValue();
                }
            }
        }

        return bestCategory != null ? bestCategory : null;
    }

    public BigDecimal getAmount(String text) {
        String lower = text.toLowerCase().trim();
        // 1. Ищем сумму
        Matcher amountMatcher = AMOUNT_PATTERN.matcher(lower);
        if (!amountMatcher.find()) {
            return null; // Нет числа — не трата
        }

        BigDecimal amount = parseAmount(amountMatcher.group(1));
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return amount;
    }

    public record SimpleResult(BigDecimal amount, Category category) {}
}