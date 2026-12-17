package kz.cinebox;

import kz.cinebox.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Модель: проверка данных, наследование и полиморфизм")
class ModelTest {

    @Test @DisplayName("Фильм считает длительность в секундах")
    void movieDuration() {
        assertEquals(120, new Movie(1, "A", "", 2000, 2).getDurationSec());
    }

    @Test @DisplayName("Нельзя создать фильм с пустым названием, нулевой длительностью или неверным годом")
    void movieValidation() {
        assertThrows(IllegalArgumentException.class, () -> new Movie(1, " ", "", 2000, 90));
        assertThrows(IllegalArgumentException.class, () -> new Movie(1, "A", "", 2000, 0));
        assertThrows(IllegalArgumentException.class, () -> new Movie(1, "A", "", 1500, 90));
    }

    @Test @DisplayName("Серия проверяет номер, название и длительность")
    void episodeValidation() {
        assertEquals("S1E2 Пилот", new Episode(1, 1, 2, "Пилот", 40).getName());
        assertThrows(IllegalArgumentException.class, () -> new Episode(1, 0, 1, "A", 40));
        assertThrows(IllegalArgumentException.class, () -> new Episode(1, 1, 1, "", 40));
    }

    @Test @DisplayName("Полиморфизм: Movie и Series по-разному отвечают на getType() и getDetails()")
    void contentPolymorphism() {
        List<Content> list = List.of(new Movie(1, "Фильм", "", 2020, 100), new Series(2, "Сериал", "", 2020, 8));
        assertEquals(ContentType.MOVIE, list.get(0).getType());
        assertEquals(ContentType.SERIES, list.get(1).getType());
        assertEquals("Фильм · 100 мин", list.get(0).getDetails());
        assertEquals("Сериал · серий: 8", list.get(1).getDetails());
    }

    @Test @DisplayName("Фабрика User.of создаёт Admin или Viewer с разными правами")
    void userFactory() {
        User admin = User.of(1, "a", Role.ADMIN);
        User viewer = User.of(2, "v", Role.VIEWER);
        assertInstanceOf(Admin.class, admin);
        assertInstanceOf(Viewer.class, viewer);
        assertTrue(admin.canManageCatalog());
        assertFalse(viewer.canManageCatalog());
        assertFalse(admin.needsSubscription());
        assertTrue(viewer.needsSubscription());
    }

    @Test @DisplayName("Список жанров снаружи изменить нельзя (инкапсуляция)")
    void genresAreEncapsulated() {
        var movie = new Movie(1, "A", "", 2000, 90);
        movie.setGenres(List.of("Драма"));
        assertThrows(UnsupportedOperationException.class, () -> movie.getGenres().add("Комедия"));
    }

    @Test @DisplayName("Тариф BASIC разрешает только фильмы, PREMIUM — всё")
    void planRules() {
        var movie = new Movie(1, "A", "", 2000, 90);
        var series = new Series(2, "B", "", 2000);
        assertTrue(Plan.BASIC.allows(movie));
        assertFalse(Plan.BASIC.allows(series));
        assertTrue(Plan.PREMIUM.allows(series));
    }

    @Test @DisplayName("Подписка активна с даты начала до даты окончания (не включая её)")
    void subscriptionPeriod() {
        var s = new Subscription(Plan.BASIC, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertTrue(s.isActive(LocalDate.of(2026, 1, 1)));
        assertTrue(s.isActive(LocalDate.of(2026, 1, 30)));
        assertFalse(s.isActive(LocalDate.of(2026, 1, 31)));
        assertFalse(s.isActive(LocalDate.of(2025, 12, 31)));
        assertEquals(10, s.daysLeft(LocalDate.of(2026, 1, 21)));
        assertThrows(IllegalArgumentException.class,
                () -> new Subscription(Plan.BASIC, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 5)));
    }
}
