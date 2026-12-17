package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.time.LocalDate;
import java.util.Optional;

/** Реализация SubscriptionRepository на JDBC + PostgreSQL. */
public class JdbcSubscriptionRepository implements SubscriptionRepository {
    private final Db db;

    public JdbcSubscriptionRepository(Db db) { this.db = db; }

    @Override
    public Optional<Subscription> latest(int userId) {
        return db.queryOne("""
            SELECT plan, start_date, end_date FROM subscriptions
            WHERE user_id = ? ORDER BY id DESC LIMIT 1""",
            r -> new Subscription(Plan.valueOf(r.getString("plan")),
                    r.getObject("start_date", LocalDate.class),
                    r.getObject("end_date", LocalDate.class)), userId);
    }

    @Override
    public void add(int userId, Subscription s) {
        db.update("INSERT INTO subscriptions(user_id, plan, start_date, end_date) VALUES (?, ?, ?, ?)",
                userId, s.plan().name(), s.start(), s.end());
    }
}
