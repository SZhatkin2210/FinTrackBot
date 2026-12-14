package org.example.finbot.TrackingService;

import lombok.Getter;
import lombok.Setter;

@Getter
public enum Category {

    FOOD("Еда", "🍔", "Продукты, рестораны, кафе, фастфуд"),
    TRANSPORT("Транспорт", "🚗", "Такси, бензин, метро, автобус, парковка"),
    ENTERTAINMENT("Развлечения", "🎬", "Кино, бары, клубы, игры, хобби"),
    HEALTH("Здоровье", "💊", "Аптеки, врачи, спортзал, медицина"),
    CLOTHES("Одежда", "👕", "Одежда, обувь, аксессуары"),
    HOME("Дом", "🏠", "Аренда, коммуналка, ремонт, мебель"),
    SUBSCRIPTIONS("Подписки", "📱", "Netflix, Spotify, Яндекс.Плюс, мобильная связь"),
    EDUCATION("Образование", "📚", "Курсы, книги, обучение"),
    GIFTS("Подарки", "🎁", "Подарки, благотворительность"),
    OTHER("Другое", "📦", "Всё остальное");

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

