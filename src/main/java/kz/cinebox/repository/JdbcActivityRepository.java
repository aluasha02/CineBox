package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.util.*;

/** Реализация ActivityRepository на JDBC + PostgreSQL. */
public class JdbcActivityRepository implements ActivityRepository {
    private final Db db;

    public JdbcActivityRepository(Db db) { this.db = db; }

    @Override
    public void addFavorite(int userId, int contentId) {
        db.update("INSERT INTO favorites(user_id, content_id) VALUES (?, ?) ON CONFLICT DO NOTHING", userId, contentId);
    }

    @Override
    public void removeFavorite(int userId, int contentId) {
        db.update("DELETE FROM favorites WHERE user_id = ? AND content_id = ?", userId, contentId);
    }

    @Override
    public Set<Integer> favorites(int userId) {
        return new HashSet<>(db.query("SELECT content_id FROM favorites WHERE user_id = ?", r -> r.getInt(1), userId));
    }

    @Override
    public void saveReview(int userId, int contentId, int rating, String comment) {
        // один отзыв на пользователя: повторная отправка обновляет оценку
        db.update("""
            INSERT INTO reviews(user_id, content_id, rating, comment) VALUES (?, ?, ?, ?)
            ON CONFLICT (user_id, content_id)
            DO UPDATE SET rating = EXCLUDED.rating, comment = EXCLUDED.comment, created_at = NOW()""",
            userId, contentId, rating, comment);
    }

    @Override
    public List<Review> reviews(int contentId) {
        return db.query("""
            SELECT u.username, r.rating, r.comment FROM reviews r JOIN users u ON u.id = r.user_id
            WHERE r.content_id = ? ORDER BY r.created_at DESC""",
            r -> new Review(r.getString(1), r.getInt(2), r.getString(3)), contentId);
    }

    /** Фильм хранится в movie_id, серия в episode_id. switch по sealed-интерфейсу проверен компилятором. */
    private static String column(Playable item) {
        return switch (item) {
            case Movie m -> "movie_id";
            case Episode e -> "episode_id";
        };
    }

    @Override
    public int progress(int userId, Playable item) {
        return db.queryOne("SELECT progress_sec FROM watch_history WHERE user_id = ? AND " + column(item) + " = ?",
                r -> r.getInt(1), userId, item.getId()).orElse(0);
    }

    @Override
    public void saveProgress(int userId, Playable item, int seconds) {
        String col = column(item);
        db.update("INSERT INTO watch_history(user_id, " + col + ", progress_sec) VALUES (?, ?, ?) "
                + "ON CONFLICT (user_id, " + col + ") DO UPDATE SET progress_sec = EXCLUDED.progress_sec, watched_at = NOW()",
                userId, item.getId(), seconds);
    }
}
