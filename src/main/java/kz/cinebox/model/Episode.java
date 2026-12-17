package kz.cinebox.model;

/** Серия сериала. Связана с сериалом через сезон (ассоциация в БД: episodes → seasons → series). */
public final class Episode implements Playable {
    private final int id, season, number, minutes;
    private final String title;

    public Episode(int id, int season, int number, String title, int minutes) {
        if (season <= 0 || number <= 0)
            throw new IllegalArgumentException("Номер сезона и серии должен быть больше 0");
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Введите название серии");
        if (minutes <= 0)
            throw new IllegalArgumentException("Длительность должна быть больше 0");
        this.id = id;
        this.season = season;
        this.number = number;
        this.title = title.trim();
        this.minutes = minutes;
    }

    public int getSeason() { return season; }
    public int getNumber() { return number; }
    public String getTitle() { return title; }
    public int getMinutes() { return minutes; }

    @Override public int getId() { return id; }
    @Override public String getName() { return "S" + season + "E" + number + " " + title; }
    @Override public int getDurationSec() { return minutes * 60; }
    @Override public String toString() { return getName() + " (" + minutes + " мин)"; }
}
