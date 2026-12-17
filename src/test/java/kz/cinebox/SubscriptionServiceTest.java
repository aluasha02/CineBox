package kz.cinebox;

import kz.cinebox.fake.InMemorySubscriptionRepository;
import kz.cinebox.model.*;
import kz.cinebox.service.*;
import org.junit.jupiter.api.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Подписки и доступ к просмотру")
class SubscriptionServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private final User viewer = new Viewer(1, "viewer");
    private final Movie movie = new Movie(1, "Фильм", "", 2020, 100);
    private final Series series = new Series(2, "Сериал", "", 2020);
    private InMemorySubscriptionRepository repo;

    @BeforeEach
    void setUp() {
        repo = new InMemorySubscriptionRepository();
    }

    /** Сервис с «замороженной» датой. */
    private SubscriptionService at(LocalDate date) {
        return new SubscriptionService(repo, Clock.fixed(date.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault()));
    }

    @Test @DisplayName("Без подписки смотреть нельзя, администратору можно")
    void noSubscription() {
        var subs = at(TODAY);
        assertThrows(AccessDeniedException.class, () -> subs.checkCanWatch(viewer, movie));
        assertDoesNotThrow(() -> subs.checkCanWatch(new Admin(9, "admin"), series));
    }

    @Test @DisplayName("BASIC открывает фильмы, но не сериалы")
    void basicPlan() {
        var subs = at(TODAY);
        subs.subscribe(viewer, Plan.BASIC);
        assertDoesNotThrow(() -> subs.checkCanWatch(viewer, movie));
        assertThrows(AccessDeniedException.class, () -> subs.checkCanWatch(viewer, series));
    }

    @Test @DisplayName("PREMIUM открывает сериалы")
    void premiumPlan() {
        var subs = at(TODAY);
        subs.subscribe(viewer, Plan.PREMIUM);
        assertDoesNotThrow(() -> subs.checkCanWatch(viewer, series));
    }

    @Test @DisplayName("Подписка действует 30 дней, затем доступ закрывается")
    void expires() {
        var s = at(TODAY).subscribe(viewer, Plan.PREMIUM);
        assertEquals(TODAY.plusDays(30), s.end());
        assertTrue(at(TODAY.plusDays(29)).active(viewer).isPresent());
        assertTrue(at(TODAY.plusDays(30)).active(viewer).isEmpty());
        assertThrows(AccessDeniedException.class, () -> at(TODAY.plusDays(31)).checkCanWatch(viewer, movie));
    }

    @Test @DisplayName("Повторная покупка того же тарифа продлевает срок")
    void extend() {
        at(TODAY).subscribe(viewer, Plan.BASIC);
        var second = at(TODAY.plusDays(10)).subscribe(viewer, Plan.BASIC);
        assertEquals(TODAY.plusDays(60), second.end());
    }

    @Test @DisplayName("Администратору оформить подписку нельзя")
    void adminCannotSubscribe() {
        assertThrows(IllegalArgumentException.class, () -> at(TODAY).subscribe(new Admin(9, "a"), Plan.BASIC));
    }
}
