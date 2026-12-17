package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.sql.*;
import java.util.*;

/** Реализация ContentRepository на JDBC + PostgreSQL. */
public class JdbcContentRepository implements ContentRepository {
    private final Db db;

    public JdbcContentRepository(Db db) { this.db = db; }

    // Общая часть запроса: данные контента, длительность фильма, число серий, жанры и средняя оценка
    private static final String SELECT = """
        SELECT c.id, c.type, c.title, c.description, c.release_year, c.poster_path, m.duration_min,
               (SELECT COUNT(*) FROM episodes e JOIN seasons s ON s.id = e.season_id
                 WHERE s.series_id = c.id) AS episode_count,
               (SELECT string_agg(g.name, '|' ORDER BY g.name) FROM content_genres cg
                  JOIN genres g ON g.id = cg.genre_id WHERE cg.content_id = c.id) AS genres,
               (SELECT AVG(r.rating) FROM reviews r WHERE r.content_id = c.id) AS rating
        FROM content c LEFT JOIN movies m ON m.content_id = c.id
        """;

    private static Content map(ResultSet r) throws SQLException {
        int id = r.getInt("id");
        int year = r.getInt("release_year");
        String title = r.getString("title");
        String description = r.getString("description");
        Content c = ContentType.valueOf(r.getString("type")) == ContentType.MOVIE
                ? new Movie(id, title, description, year, r.getInt("duration_min"))
                : new Series(id, title, description, year, r.getInt("episode_count"));
        String genres = r.getString("genres");
        if (genres != null) c.setGenres(List.of(genres.split("\\|")));
        c.setPosterPath(r.getString("poster_path"));
        c.setRating(r.getDouble("rating"));
        return c;
    }

    @Override
    public List<Content> search(String text, String genre) {
        String like = "%" + text + "%";
        return db.query(SELECT + """
            WHERE (c.title ILIKE ? OR c.description ILIKE ?)
              AND (? = '' OR EXISTS (SELECT 1 FROM content_genres cg JOIN genres g ON g.id = cg.genre_id
                                     WHERE cg.content_id = c.id AND g.name = ?))
            ORDER BY c.title""", JdbcContentRepository::map, like, like, genre, genre);
    }

    @Override
    public Optional<Content> findById(int id) {
        return db.queryOne(SELECT + " WHERE c.id = ?", JdbcContentRepository::map, id);
    }

    @Override
    public int save(Content c) {
        Integer year = c.getYear() == 0 ? null : c.getYear();
        if (c.getId() == 0) {
            // CTE: content и movies/series заполняются одним запросом
            String insert = """
                WITH n AS (INSERT INTO content(type, title, description, release_year, poster_path)
                           VALUES (?, ?, ?, ?, ?) RETURNING id)
                """;
            if (c instanceof Movie m) {
                return db.queryOne(insert + "INSERT INTO movies(content_id, duration_min) SELECT id, ? FROM n RETURNING content_id",
                        r -> r.getInt(1), c.getType().name(), c.getTitle(), c.getDescription(), year,
                        c.getPosterPath(), m.getMinutes()).orElseThrow();
            }
            return db.queryOne(insert + "INSERT INTO series(content_id) SELECT id FROM n RETURNING content_id",
                    r -> r.getInt(1), c.getType().name(), c.getTitle(), c.getDescription(), year,
                    c.getPosterPath()).orElseThrow();
        }
        db.transaction(conn -> {
            Db.execute(conn, "UPDATE content SET title = ?, description = ?, release_year = ?, poster_path = ? WHERE id = ?",
                    c.getTitle(), c.getDescription(), year, c.getPosterPath(), c.getId());
            if (c instanceof Movie m)
                Db.execute(conn, "UPDATE movies SET duration_min = ? WHERE content_id = ?", m.getMinutes(), c.getId());
        });
        return c.getId();
    }

    @Override
    public void delete(int id) {
        // movies, series, seasons, episodes, отзывы и избранное удаляются каскадно (ON DELETE CASCADE)
        db.update("DELETE FROM content WHERE id = ?", id);
    }

    @Override
    public List<Episode> episodes(int seriesId) {
        return db.query("""
            SELECT e.id, s.number AS season, e.number, e.title, e.duration_min
            FROM episodes e JOIN seasons s ON s.id = e.season_id
            WHERE s.series_id = ? ORDER BY s.number, e.number""",
            r -> new Episode(r.getInt("id"), r.getInt("season"), r.getInt("number"),
                    r.getString("title"), r.getInt("duration_min")), seriesId);
    }

    @Override
    public void addEpisode(int seriesId, Episode e) {
        db.transaction(conn -> {
            Db.execute(conn, "INSERT INTO seasons(series_id, number) VALUES (?, ?) ON CONFLICT (series_id, number) DO NOTHING",
                    seriesId, e.getSeason());
            Db.execute(conn, """
                INSERT INTO episodes(season_id, number, title, duration_min)
                SELECT id, ?, ?, ? FROM seasons WHERE series_id = ? AND number = ?""",
                    e.getNumber(), e.getTitle(), e.getMinutes(), seriesId, e.getSeason());
        });
    }

    @Override
    public List<String> genres() {
        return db.query("SELECT name FROM genres ORDER BY name", r -> r.getString(1));
    }

    @Override
    public void setGenres(int contentId, List<String> genres) {
        db.transaction(conn -> {
            Db.execute(conn, "DELETE FROM content_genres WHERE content_id = ?", contentId);
            for (String name : genres) {
                Db.execute(conn, "INSERT INTO genres(name) VALUES (?) ON CONFLICT (name) DO NOTHING", name);
                Db.execute(conn, """
                    INSERT INTO content_genres(content_id, genre_id)
                    SELECT ?, id FROM genres WHERE name = ? ON CONFLICT DO NOTHING""", contentId, name);
            }
        });
    }
}
