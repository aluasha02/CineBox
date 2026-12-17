package kz.cinebox;

import kz.cinebox.fake.InMemoryActivityRepository;
import kz.cinebox.model.*;
import kz.cinebox.service.ActivityService;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Избранное, отзывы и прогресс просмотра")
class ActivityServiceTest {
    private final User user = new Viewer(5, "viewer");
    private final Movie movie = new Movie(10, "Фильм", "", 2020, 100);
    private ActivityService activity;

    @BeforeEach
    void setUp() {
        activity = new ActivityService(new InMemoryActivityRepository());
    }

    @Test @DisplayName("Избранное добавляется и убирается повторным нажатием")
    void toggleFavorite() {
        assertTrue(activity.toggleFavorite(user, movie));
        assertTrue(activity.favorites(user).contains(10));
        assertFalse(activity.toggleFavorite(user, movie));
        assertTrue(activity.favorites(user).isEmpty());
    }

    @Test @DisplayName("Оценка должна быть от 1 до 10; повторный отзыв заменяет старый")
    void reviews() {
        assertThrows(IllegalArgumentException.class, () -> activity.review(user, movie, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> activity.review(user, movie, 11, ""));
        activity.review(user, movie, 7, "Неплохо");
        activity.review(user, movie, 9, "Пересмотрел — отлично");
        var list = activity.reviews(movie);
        assertEquals(1, list.size());
        assertEquals(9, list.get(0).rating());
    }

    @Test @DisplayName("Прогресс сохраняется; досмотренный фильм начинается сначала")
    void progress() {
        activity.saveProgress(user, movie, 30 * 60);
        assertEquals(30 * 60, activity.resumePosition(user, movie));
        activity.saveProgress(user, movie, 999_999);   // больше длительности — обрезается
        assertEquals(0, activity.resumePosition(user, movie));
    }
}
