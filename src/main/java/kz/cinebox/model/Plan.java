package kz.cinebox.model;

/**
 * Тариф подписки. Каждое значение по-своему реализует allows(),
 * это паттерн «Стратегия»: правило доступа выбирается вместе с тарифом.
 */
public enum Plan {
    BASIC("Базовый", 1990, "Все фильмы каталога") {
        @Override public boolean allows(Content content) {
            return content.getType() == ContentType.MOVIE;
        }
    },
    PREMIUM("Премиум", 3490, "Фильмы и сериалы") {
        @Override public boolean allows(Content content) {
            return true;
        }
    };

    public static final int DAYS = 30;

    private final String label;
    private final int priceKzt;
    private final String description;

    Plan(String label, int priceKzt, String description) {
        this.label = label;
        this.priceKzt = priceKzt;
        this.description = description;
    }

    public abstract boolean allows(Content content);

    public String getLabel() { return label; }
    public int getPriceKzt() { return priceKzt; }
    public String getDescription() { return description; }

    @Override public String toString() { return label; }
}
