package kz.cinebox.model;

/** Фильм: наследует общие поля Content и может воспроизводиться (Playable). */
public final class Movie extends Content implements Playable {
    private final int minutes;

    public Movie(int id, String title, String description, int year, int minutes) {
        super(id, title, description, year);
        if (minutes <= 0) throw new IllegalArgumentException("Длительность должна быть больше 0");
        if (minutes > 1000) throw new IllegalArgumentException("Слишком большая длительность");
        this.minutes = minutes;
    }

    public int getMinutes() { return minutes; }

    @Override public ContentType getType() { return ContentType.MOVIE; }
    @Override public String getDetails() { return "Фильм · " + minutes + " мин"; }
    @Override public String getName() { return getTitle(); }
    @Override public int getDurationSec() { return minutes * 60; }
}
