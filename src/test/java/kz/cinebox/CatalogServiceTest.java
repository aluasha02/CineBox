package kz.cinebox;

import kz.cinebox.fake.InMemoryContentRepository;
import kz.cinebox.model.*;
import kz.cinebox.service.*;
import org.junit.jupiter.api.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Каталог: CRUD, жанры, серии и права доступа")
class CatalogServiceTest {
    private final User admin = new Admin(1, "admin");
    private final User viewer = new Viewer(2, "viewer");
    private CatalogService catalog;

    @BeforeEach
    void setUp() {
        catalog = new CatalogService(new InMemoryContentRepository());
    }

    @Test @DisplayName("CRUD: создать, найти, изменить и удалить фильм")
    void crud() {
        int id = catalog.save(admin, new Movie(0, "Интерстеллар", "Космос", 2014, 169), List.of("Фантастика"));
        assertTrue(id > 0);

        var found = catalog.find(id).orElseThrow();
        assertEquals("Интерстеллар", found.getTitle());
        assertEquals(List.of("Фантастика"), found.getGenres());

        catalog.save(admin, new Movie(id, "Интерстеллар (2014)", "Космос", 2014, 170), List.of("Фантастика", "Драма"));
        var updated = (Movie) catalog.find(id).orElseThrow();
        assertEquals(170, updated.getMinutes());
        assertEquals(List.of("Драма", "Фантастика"), updated.getGenres());

        catalog.delete(admin, updated);
        assertTrue(catalog.find(id).isEmpty());
    }

    @Test @DisplayName("Поиск по названию и фильтр по жанру")
    void search() {
        catalog.save(admin, new Movie(0, "Интерстеллар", "", 2014, 169), List.of("Фантастика"));
        catalog.save(admin, new Series(0, "Шерлок", "", 2010), List.of("Детектив"));
        assertEquals(1, catalog.search("шерл", "").size());
        assertEquals(2, catalog.search("", "").size());
        assertEquals("Интерстеллар", catalog.search("", "Фантастика").get(0).getTitle());
    }

    @Test @DisplayName("Пустые и повторяющиеся жанры отбрасываются")
    void genresCleaned() {
        int id = catalog.save(admin, new Movie(0, "A", "", 2000, 90), List.of(" Драма ", "Драма", ""));
        assertEquals(List.of("Драма"), catalog.find(id).orElseThrow().getGenres());
    }

    @Test @DisplayName("Зритель не может менять каталог")
    void viewerCannotEdit() {
        var movie = new Movie(0, "A", "", 2000, 90);
        assertThrows(AccessDeniedException.class, () -> catalog.save(viewer, movie, List.of()));
        assertThrows(AccessDeniedException.class, () -> catalog.delete(viewer, movie));
    }

    @Test @DisplayName("Серии добавляются только к сериалу и без повторов")
    void episodes() {
        int seriesId = catalog.save(admin, new Series(0, "Шерлок", "", 2010), List.of());
        Content series = catalog.find(seriesId).orElseThrow();
        catalog.addEpisode(admin, series, new Episode(0, 1, 1, "Этюд в розовых тонах", 88));
        assertEquals(1, catalog.playables(series).size());

        assertThrows(IllegalArgumentException.class,
                () -> catalog.addEpisode(admin, series, new Episode(0, 1, 1, "Повтор", 80)));

        int movieId = catalog.save(admin, new Movie(0, "Фильм", "", 2000, 90), List.of());
        Content movie = catalog.find(movieId).orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> catalog.addEpisode(admin, movie, new Episode(0, 1, 1, "X", 30)));
        assertEquals(List.of(movie), catalog.playables(movie));   // фильм воспроизводится сам
    }
}
