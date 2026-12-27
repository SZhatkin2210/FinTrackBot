package org.example.finbot.TrackingService.Entityes;

import lombok.Getter;

@Getter
public enum Category {

    FOOD("Еда", "🍔", "Продукты, рестораны, кафе, фастфуд, доставка еды"),
    TRANSPORT("Транспорт", "🚗", "Такси, бензин, метро, автобус, парковка, каршеринг"),
    HOUSING("Жильё", "🏠", "Аренда, коммуналка, ремонт, мебель, ЖКХ"),
    HEALTH("Здоровье", "💊", "Аптеки, врачи, спортзал, медицина, БАДы"),
    BEAUTY("Красота", "💄", "Салоны, косметика, парикмахерская, спа"),
    CLOTHES("Одежда", "👕", "Одежда, обувь, аксессуары"),
    ENTERTAINMENT("Развлечения", "🎬", "Кино, бары, клубы, игры, хобби, концерты"),
    SUBSCRIPTIONS("Подписки", "📱", "Netflix, Spotify, Яндекс.Плюс, онлайн-сервисы"),
    COMMUNICATION("Связь", "📞", "Мобильная связь, интернет, телефония"),
    EDUCATION("Образование", "📚", "Курсы, книги, обучение, репетиторы"),
    GIFTS("Подарки", "🎁", "Подарки, праздники, благотворительность"),
    FAMILY("Семья и дети", "👶", "Детский сад, школа, игрушки, детские товары"),
    PETS("Животные", "🐾", "Корм, ветеринар, зоотовары"),
    MARKETPLACE("Маркетплейсы", "📦", "Ozon, Wildberries, Яндекс.Маркет, Авито"),
    TRANSFER("Переводы", "💸", "Переводы людям, на другие счета, между своими"),
    LOANS("Кредиты", "🏦", "Кредиты, ипотека, рассрочки, микрозаймы"),
    DEBTS("Долги", "📝", "Вернул долг, взял в долг, расписки"),
    OTHER("Другое", "❓", "Всё остальное");
    private final String displayName;
    private final String emoji;
    private final String description;

    Category(String displayName, String emoji, String description) {
        this.displayName = displayName;
        this.emoji = emoji;
        this.description = description;
    }

    /**
     * Возвращает все категории в формате для inline-кнопок Telegram
     */
    public static String[] getDisplayNames() {
        return java.util.Arrays.stream(values())
                .map(Category::getDisplayName)
                .toArray(String[]::new);
    }

    /**
     * Находит категорию по отображаемому имени (без учёта регистра)
     */
    public static Category fromDisplayName(String name) {
        if (name == null) return OTHER;

        return java.util.Arrays.stream(values())
                .filter(cat -> cat.displayName.equalsIgnoreCase(name.trim()))
                .findFirst()
                .orElse(OTHER);
    }

    /**
     * Форматирует категорию для отображения в Telegram
     */
    public String toDisplayString() {
        return emoji + " " + displayName;
    }

    /**
     * Форматирует список всех категорий для меню
     */
    public static String getAllCategoriesDisplay() {
        StringBuilder sb = new StringBuilder("📊 Категории трат:\n\n");
        for (Category cat : values()) {
            sb.append(cat.emoji).append(" ").append(cat.displayName)
                    .append(" — ").append(cat.description).append("\n");
        }
        return sb.toString();
    }
}

