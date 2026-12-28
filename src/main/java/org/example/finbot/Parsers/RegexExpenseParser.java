package org.example.finbot.Parsers;

import lombok.extern.slf4j.Slf4j;
import org.example.finbot.TrackingService.Entityes.Category;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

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
            // 🍔 Еда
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
            Map.entry("доставка еды", Category.FOOD),
            Map.entry("яндекс еда", Category.FOOD),

            // 🚗 Транспорт
            Map.entry("такси", Category.TRANSPORT),
            Map.entry("бензин", Category.TRANSPORT),
            Map.entry("топливо", Category.TRANSPORT),
            Map.entry("метро", Category.TRANSPORT),
            Map.entry("автобус", Category.TRANSPORT),
            Map.entry("трамвай", Category.TRANSPORT),
            Map.entry("троллейбус", Category.TRANSPORT),
            Map.entry("uber", Category.TRANSPORT),
            Map.entry("яндекс такси", Category.TRANSPORT),
            Map.entry("ситимобил", Category.TRANSPORT),
            Map.entry("заправка", Category.TRANSPORT),
            Map.entry("парковка", Category.TRANSPORT),
            Map.entry("билет", Category.TRANSPORT),
            Map.entry("каршеринг", Category.TRANSPORT),
            Map.entry("делимобиль", Category.TRANSPORT),

            // 🏠 Жильё (бывший HOME)
            Map.entry("аренд", Category.HOUSING),
            Map.entry("квартир", Category.HOUSING),
            Map.entry("жильё", Category.HOUSING),
            Map.entry("жилье", Category.HOUSING),
            Map.entry("коммуналк", Category.HOUSING),
            Map.entry("жкх", Category.HOUSING),
            Map.entry("электричеств", Category.HOUSING),
            Map.entry("газ", Category.HOUSING),
            Map.entry("водоканал", Category.HOUSING),
            Map.entry("мебель", Category.HOUSING),
            Map.entry("ремонт", Category.HOUSING),
            Map.entry("хостел", Category.HOUSING),
            Map.entry("отель", Category.HOUSING),
            Map.entry("ипотек", Category.HOUSING),

            // 💊 Здоровье
            Map.entry("аптека", Category.HEALTH),
            Map.entry("лекарств", Category.HEALTH),
            Map.entry("врач", Category.HEALTH),
            Map.entry("больниц", Category.HEALTH),
            Map.entry("стоматолог", Category.HEALTH),
            Map.entry("фитнес", Category.HEALTH),
            Map.entry("спортзал", Category.HEALTH),
            Map.entry("тренировк", Category.HEALTH),
            Map.entry("бады", Category.HEALTH),
            Map.entry("витамины", Category.HEALTH),
            Map.entry("анализы", Category.HEALTH),
            Map.entry("медицин", Category.HEALTH),

            // 💄 Красота
            Map.entry("салон", Category.BEAUTY),
            Map.entry("косметик", Category.BEAUTY),
            Map.entry("парикмахер", Category.BEAUTY),
            Map.entry("стрижк", Category.BEAUTY),
            Map.entry("маникюр", Category.BEAUTY),
            Map.entry("педикюр", Category.BEAUTY),
            Map.entry("спа", Category.BEAUTY),
            Map.entry("барбершоп", Category.BEAUTY),
            Map.entry("красот", Category.BEAUTY),
            Map.entry("ламинирование", Category.BEAUTY),
            Map.entry("окрашиван", Category.BEAUTY),

            // 👕 Одежда
            Map.entry("одежд", Category.CLOTHES),
            Map.entry("обувь", Category.CLOTHES),
            Map.entry("футболк", Category.CLOTHES),
            Map.entry("джинс", Category.CLOTHES),
            Map.entry("zara", Category.CLOTHES),
            Map.entry("hm", Category.CLOTHES),
            Map.entry("h&m", Category.CLOTHES),
            Map.entry("uniqlo", Category.CLOTHES),
            Map.entry("lamoda", Category.CLOTHES),
            Map.entry("куртк", Category.CLOTHES),
            Map.entry("кроссовк", Category.CLOTHES),
            Map.entry("аксессуар", Category.CLOTHES),

            // 🎬 Развлечения
            Map.entry("кино", Category.ENTERTAINMENT),
            Map.entry("фильм", Category.ENTERTAINMENT),
            Map.entry("бар", Category.ENTERTAINMENT),
            Map.entry("клуб", Category.ENTERTAINMENT),
            Map.entry("концерт", Category.ENTERTAINMENT),
            Map.entry("игра", Category.ENTERTAINMENT),
            Map.entry("steam", Category.ENTERTAINMENT),
            Map.entry("playstation", Category.ENTERTAINMENT),
            Map.entry("xbox", Category.ENTERTAINMENT),
            Map.entry("театр", Category.ENTERTAINMENT),
            Map.entry("отдых", Category.ENTERTAINMENT),
            Map.entry("пиво", Category.ENTERTAINMENT),
            Map.entry("вино", Category.ENTERTAINMENT),

            // 📱 Подписки
            Map.entry("netflix", Category.SUBSCRIPTIONS),
            Map.entry("spotify", Category.SUBSCRIPTIONS),
            Map.entry("youtube", Category.SUBSCRIPTIONS),
            Map.entry("плюс", Category.SUBSCRIPTIONS),
            Map.entry("подписк", Category.SUBSCRIPTIONS),
            Map.entry("музык", Category.SUBSCRIPTIONS),
            Map.entry("кинопоиск", Category.SUBSCRIPTIONS),
            Map.entry("ivi", Category.SUBSCRIPTIONS),
            Map.entry("окко", Category.SUBSCRIPTIONS),
            Map.entry("яндекс плюс", Category.SUBSCRIPTIONS),
            Map.entry("apple music", Category.SUBSCRIPTIONS),
            Map.entry("disney", Category.SUBSCRIPTIONS),

            // 📞 Связь
            Map.entry("связь", Category.COMMUNICATION),
            Map.entry("телефон", Category.COMMUNICATION),
            Map.entry("мобильн", Category.COMMUNICATION),
            Map.entry("интернет", Category.COMMUNICATION),
            Map.entry("мтс", Category.COMMUNICATION),
            Map.entry("билайн", Category.COMMUNICATION),
            Map.entry("мегафон", Category.COMMUNICATION),
            Map.entry("теле2", Category.COMMUNICATION),
            Map.entry("йота", Category.COMMUNICATION),
            Map.entry("оператор", Category.COMMUNICATION),
            Map.entry("симк", Category.COMMUNICATION),
            Map.entry("тариф", Category.COMMUNICATION),

            // 📚 Образование
            Map.entry("книг", Category.EDUCATION),
            Map.entry("курс", Category.EDUCATION),
            Map.entry("обучени", Category.EDUCATION),
            Map.entry("университет", Category.EDUCATION),
            Map.entry("школа", Category.EDUCATION),
            Map.entry("репетитор", Category.EDUCATION),
            Map.entry("лекци", Category.EDUCATION),
            Map.entry("семинар", Category.EDUCATION),
            Map.entry("учебник", Category.EDUCATION),

            // 🎁 Подарки
            Map.entry("подарок", Category.GIFTS),
            Map.entry("праздник", Category.GIFTS),
            Map.entry("день рождени", Category.GIFTS),
            Map.entry("новый год", Category.GIFTS),
            Map.entry("8 марта", Category.GIFTS),
            Map.entry("23 февраля", Category.GIFTS),
            Map.entry("благотворительность", Category.GIFTS),
            Map.entry("донат", Category.GIFTS),

            // 👶 Семья и дети
            Map.entry("дети", Category.FAMILY),
            Map.entry("ребенок", Category.FAMILY),
            Map.entry("ребёнок", Category.FAMILY),
            Map.entry("детский сад", Category.FAMILY),
            Map.entry("игрушк", Category.FAMILY),
            Map.entry("подгузник", Category.FAMILY),
            Map.entry("семья", Category.FAMILY),
            Map.entry("детское", Category.FAMILY),
            Map.entry("коляск", Category.FAMILY),
            Map.entry("школьн", Category.FAMILY),

            // 🐾 Животные
            Map.entry("животн", Category.PETS),
            Map.entry("кот", Category.PETS),
            Map.entry("кошк", Category.PETS),
            Map.entry("собак", Category.PETS),
            Map.entry("пёс", Category.PETS),
            Map.entry("корм", Category.PETS),
            Map.entry("ветеринар", Category.PETS),
            Map.entry("зоомагазин", Category.PETS),
            Map.entry("питомец", Category.PETS),
            Map.entry("наполнитель", Category.PETS),

            // 📦 Маркетплейсы
            Map.entry("ozon", Category.MARKETPLACE),
            Map.entry("wildberries", Category.MARKETPLACE),
            Map.entry("wb", Category.MARKETPLACE),
            Map.entry("яндекс маркет", Category.MARKETPLACE),
            Map.entry("авито", Category.MARKETPLACE),
            Map.entry("маркетплейс", Category.MARKETPLACE),
            Map.entry("посылк", Category.MARKETPLACE),
            Map.entry("заказ", Category.MARKETPLACE),
            Map.entry("доставк", Category.MARKETPLACE),
            Map.entry("aliexpress", Category.MARKETPLACE),

            // 💸 Переводы
            Map.entry("перевод", Category.TRANSFER),
            Map.entry("перевёл", Category.TRANSFER),
            Map.entry("перевел", Category.TRANSFER),
            Map.entry("скинул", Category.TRANSFER),
            Map.entry("отправил деньги", Category.TRANSFER),
            Map.entry("счёт", Category.TRANSFER),
            Map.entry("счет", Category.TRANSFER),
            Map.entry("карт", Category.TRANSFER),
            Map.entry("сбербанк онлайн", Category.TRANSFER),
            Map.entry("тинькофф", Category.TRANSFER),

            // 🏦 Кредиты и займы
            Map.entry("кредит", Category.LOANS),
            Map.entry("рассрочк", Category.LOANS),
            Map.entry("микрозайм", Category.LOANS),
            Map.entry("займ", Category.LOANS),
            Map.entry("банк", Category.LOANS),
            Map.entry("платёж по кредиту", Category.LOANS),
            Map.entry("платеж по кредиту", Category.LOANS),
            Map.entry("кредитная карта", Category.LOANS),

            // 📝 Долги
            Map.entry("долг", Category.DEBTS),
            Map.entry("вернул долг", Category.DEBTS),
            Map.entry("занял", Category.DEBTS),
            Map.entry("одолжил", Category.DEBTS),
            Map.entry("расписк", Category.DEBTS),
            Map.entry("должен", Category.DEBTS),
            Map.entry("вернуть долг", Category.DEBTS)
    );

    // Кэшированные паттерны для коротких ключей (≤3 символа) и ключей с цифрами
    // Для них используется строгая проверка по границам слов (\b)
    private static final Map<String, Pattern> STRICT_PATTERNS = KEYWORD_MAP.keySet().stream()
            .filter(keyword -> keyword.length() <= 3 || keyword.matches(".*\\d.*"))
            .collect(Collectors.toMap(
                    Function.identity(),
                    keyword -> Pattern.compile("\\b" + Pattern.quote(keyword) + "\\b", Pattern.CASE_INSENSITIVE)
            ));

    /**
     * Пытается распарсить текст без LLM.
     * @return результат если понял, null если не справился
     */
    public SimpleResult tryParse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        String lower = text.toLowerCase().trim();

        BigDecimal amount = getAmount(text);
        if (amount == null) {
            return null;
        }

        // Ищем категорию по ключевым словам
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

    /**
     * Ищет категорию по ключевым словам.
     * Для коротких ключей (≤3 символа) и ключей с цифрами используется строгая проверка
     * по границам слов (\b), чтобы избежать ложных срабатываний
     * (например, "газ" не должен матчиться в "магазин").
     * Для длинных ключей используется обычная проверка подстроки.
     */
    private Category findCategory(String text) {
        String bestMatch = null;
        Category bestCategory = null;

        for (Map.Entry<String, Category> entry : KEYWORD_MAP.entrySet()) {
            String keyword = entry.getKey();

            boolean matches;
            Pattern strictPattern = STRICT_PATTERNS.get(keyword);
            if (strictPattern != null) {
                // Строгая проверка: ключ должен быть отдельным словом
                matches = strictPattern.matcher(text).find();
            } else {
                // Обычная проверка подстроки для длинных ключей
                matches = text.contains(keyword);
            }

            if (matches) {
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
        // Ищем сумму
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