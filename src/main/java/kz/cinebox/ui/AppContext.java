package kz.cinebox.ui;

import kz.cinebox.repository.*;
import kz.cinebox.service.*;
import java.time.Clock;

/**
 * Все сервисы приложения в одном месте («корень композиции»).
 * Здесь выбирается конкретная реализация репозиториев (JDBC); остальной код
 * работает только с интерфейсами (принцип инверсии зависимостей, буква D в SOLID).
 */
public record AppContext(AuthService auth, CatalogService catalog,
                         ActivityService activity, SubscriptionService subscriptions) {

    public static AppContext create(Db db) {
        return new AppContext(
                new AuthService(new JdbcUserRepository(db)),
                new CatalogService(new JdbcContentRepository(db)),
                new ActivityService(new JdbcActivityRepository(db)),
                new SubscriptionService(new JdbcSubscriptionRepository(db), Clock.systemDefaultZone()));
    }
}
