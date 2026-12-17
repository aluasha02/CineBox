package kz.cinebox.model;

/** Тип контента. Значение name() совпадает со значением столбца content.type в БД. */
public enum ContentType {
    MOVIE("Фильм"),
    SERIES("Сериал");

    private final String label;

    ContentType(String label) { this.label = label; }

    public String getLabel() { return label; }

    @Override public String toString() { return label; }
}
