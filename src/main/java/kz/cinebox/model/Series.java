package kz.cinebox.model;

/** Сериал. Сам сериал не воспроизводится, воспроизводятся его серии (Episode). */
public final class Series extends Content {
    private final int episodeCount;

    public Series(int id, String title, String description, int year) {
        this(id, title, description, year, 0);
    }

    public Series(int id, String title, String description, int year, int episodeCount) {
        super(id, title, description, year);
        this.episodeCount = episodeCount;
    }

    public int getEpisodeCount() { return episodeCount; }

    @Override public ContentType getType() { return ContentType.SERIES; }
    @Override public String getDetails() { return "Сериал · серий: " + episodeCount; }
}
