package kz.cinebox;

import kz.cinebox.model.*;
import kz.cinebox.repository.*;
import org.junit.jupiter.api.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Проверка работы с настоящей БД PostgreSQL через JDBC.
 * Тесты пропускаются, если нет db.properties или сервер недоступен.
 * Все созданные записи удаляются в конце теста.
 */
@DisplayName("JDBC: работа с базой PostgreSQL")
class JdbcIntegrationTest {
    private static Db db;
    private final String suffix = "_test_" + System.nanoTime();

    @BeforeAll
    static void connect() throws Exception {
        assumeTrue(Files.exists(Path.of("db.properties")), "нет db.properties — тесты БД пропущены");
        db = Db.fromFile(Path.of("db.properties"));
        try (var c = db.connect()) {
            assumeTrue(c.isValid(3), "PostgreSQL недоступен");
        } catch (Exception e) {
            assumeTrue(false, "PostgreSQL недоступен: " + e.getMessage());
        }
    }

    @Test @DisplayName("Подключение к БД и наличие таблиц")
    void connection() {
        int tables = db.queryOne("""
            SELECT COUNT(*) FROM information_schema.tables
            WHERE table_schema = 'public' AND table_name IN
              ('users','subscriptions','content','movies','series','seasons','episodes',
               'genres','content_genres','favorites','reviews','watch_history')""", r -> r.getInt(1)).orElse(0);
        assertEquals(12, tables);
    }

    @Test @DisplayName("CRUD фильма с жанрами в БД")
    void movieCrud() {
        var repo = new JdbcContentRepository(db);
        String title = "Фильм" + suffix;
        int id = repo.save(new Movie(0, title, "описание", 2020, 95));
        try {
            repo.setGenres(id, List.of("Жанр" + suffix));
            var movie = (Movie) repo.findById(id).orElseThrow();
            assertEquals(title, movie.getTitle());
            assertEquals(95, movie.getMinutes());
            assertEquals(List.of("Жанр" + suffix), movie.getGenres());
            assertEquals(1, repo.search(suffix, "Жанр" + suffix).size());

            repo.save(new Movie(id, title, "новое", 2021, 100));
            movie = (Movie) repo.findById(id).orElseThrow();
            assertEquals(100, movie.getMinutes());
            assertEquals(2021, movie.getYear());
        } finally {
            repo.delete(id);
            db.update("DELETE FROM genres WHERE name = ?", "Жанр" + suffix);
        }
        assertTrue(repo.findById(id).isEmpty());
    }

    @Test @DisplayName("Сериал и серии в БД")
    void seriesWithEpisodes() {
        var repo = new JdbcContentRepository(db);
        int id = repo.save(new Series(0, "Сериал" + suffix, "", 2020));
        try {
            repo.addEpisode(id, new Episode(0, 1, 1, "Первая", 40));
            repo.addEpisode(id, new Episode(0, 1, 2, "Вторая", 42));
            assertEquals(2, repo.episodes(id).size());
            assertEquals(2, ((Series) repo.findById(id).orElseThrow()).getEpisodeCount());
            // повторная серия нарушает UNIQUE(season_id, number) → DataException
            assertThrows(DataException.class, () -> repo.addEpisode(id, new Episode(0, 1, 1, "Повтор", 40)));
        } finally {
            repo.delete(id);   // сезоны и серии удаляются каскадно
        }
    }

    @Test @DisplayName("Пользователь, подписка, избранное, отзыв и прогресс в БД")
    void userActivity() {
        var users = new JdbcUserRepository(db);
        var content = new JdbcContentRepository(db);
        var activity = new JdbcActivityRepository(db);
        var subs = new JdbcSubscriptionRepository(db);
        var user = users.create("u" + suffix, "u" + suffix + "@test.kz", "hash", Role.VIEWER);
        int movieId = content.save(new Movie(0, "Фильм" + suffix, "", 2020, 90));
        try {
            assertTrue(users.findByName("u" + suffix).isPresent());
            assertTrue(users.emailTaken("U" + suffix + "@TEST.kz"));

            var sub = new Subscription(Plan.PREMIUM, LocalDate.now(), LocalDate.now().plusDays(30));
            subs.add(user.getId(), sub);
            assertEquals(sub, subs.latest(user.getId()).orElseThrow());

            activity.addFavorite(user.getId(), movieId);
            activity.addFavorite(user.getId(), movieId);   // повтор не ломает (ON CONFLICT DO NOTHING)
            assertEquals(Set.of(movieId), activity.favorites(user.getId()));

            activity.saveReview(user.getId(), movieId, 8, "Хорошо");
            assertEquals(8, activity.reviews(movieId).get(0).rating());
            assertEquals(8.0, content.findById(movieId).orElseThrow().getRating(), 0.001);

            var movie = (Movie) content.findById(movieId).orElseThrow();
            activity.saveProgress(user.getId(), movie, 600);
            activity.saveProgress(user.getId(), movie, 1200);
            assertEquals(1200, activity.progress(user.getId(), movie));
        } finally {
            content.delete(movieId);
            db.update("DELETE FROM users WHERE id = ?", user.getId());   // подписки удаляются каскадно
        }
    }

    @Test @DisplayName("Ограничения БД: CHECK не пропускает неверные данные")
    void constraints() {
        assertThrows(DataException.class, () ->
                db.update("INSERT INTO content(type, title, release_year) VALUES ('MOVIE', ?, 1500)", "X" + suffix));
    }

    @Test @DisplayName("Параллельные запросы из 8 потоков")
    void parallelQueries() throws Exception {
        var repo = new JdbcContentRepository(db);
        var pool = Executors.newFixedThreadPool(8);
        try {
            var tasks = new ArrayList<Callable<Integer>>();
            for (int i = 0; i < 20; i++) tasks.add(() -> repo.search("", "").size());
            var sizes = new HashSet<Integer>();
            for (var f : pool.invokeAll(tasks, 30, TimeUnit.SECONDS)) sizes.add(f.get());
            assertEquals(1, sizes.size(), "все потоки получили одинаковый результат");
        } finally {
            pool.shutdown();
        }
    }
}
