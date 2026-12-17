package kz.cinebox.model;

import java.util.*;

/**
 * Общий родитель фильмов и сериалов.
 * Абстракция: объект Content создать нельзя, только Movie или Series.
 * Инкапсуляция: поля закрыты, проверка данных выполняется в конструкторе.
 */
public abstract sealed class Content permits Movie, Series {
    private final int id;                 // 0 означает новую, ещё не сохранённую запись
    private final String title;
    private final String description;
    private final int year;               // 0 означает «год неизвестен»
    private final List<String> genres = new ArrayList<>();   // композиция: список живёт вместе с объектом
    private String posterPath;
    private double rating;                // средняя оценка, 0 если отзывов нет

    protected Content(int id, String title, String description, int year) {
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Введите название");
        if (title.trim().length() > 200)
            throw new IllegalArgumentException("Название длиннее 200 символов");
        if (year != 0 && (year < 1888 || year > 2100))
            throw new IllegalArgumentException("Год должен быть от 1888 до 2100");
        this.id = id;
        this.title = title.trim();
        this.description = description == null ? "" : description.trim();
        this.year = year;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getYear() { return year; }

    public List<String> getGenres() { return Collections.unmodifiableList(genres); }
    public void setGenres(Collection<String> list) {
        genres.clear();
        genres.addAll(list);
    }

    public String getPosterPath() { return posterPath; }
    public void setPosterPath(String posterPath) {
        this.posterPath = posterPath == null || posterPath.isBlank() ? null : posterPath;
    }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    /** Полиморфизм: каждый наследник сам сообщает свой тип и краткое описание. */
    public abstract ContentType getType();
    public abstract String getDetails();

    @Override public String toString() {
        return year == 0 ? title : title + " (" + year + ")";
    }
}
