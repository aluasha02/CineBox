package kz.cinebox.service;

import kz.cinebox.model.*;
import kz.cinebox.repository.SubscriptionRepository;
import java.time.*;
import java.util.Optional;

/**
 * Подписки и проверка доступа к просмотру.
 * Clock передаётся снаружи, чтобы в тестах можно было «подвинуть» текущую дату.
 */
public class SubscriptionService {
    private final SubscriptionRepository repo;
    private final Clock clock;

    public SubscriptionService(SubscriptionRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    public LocalDate today() { return LocalDate.now(clock); }

    /** Действующая подписка, если она есть. */
    public Optional<Subscription> active(User user) {
        return repo.latest(user.getId()).filter(s -> s.isActive(today()));
    }

    /**
     * Оформить тариф на 30 дней. Если такой же тариф уже действует, срок продлевается.
     * Оплата учебная: деньги не списываются.
     */
    public Subscription subscribe(User user, Plan plan) {
        if (!user.needsSubscription())
            throw new IllegalArgumentException("Администратору подписка не нужна");
        var current = active(user);
        LocalDate from = current.filter(s -> s.plan() == plan).map(Subscription::end).orElse(today());
        var subscription = new Subscription(plan, today(), from.plusDays(Plan.DAYS));
        repo.add(user.getId(), subscription);
        return subscription;
    }

    /** Бросает AccessDeniedException, если пользователю нельзя смотреть этот контент. */
    public void checkCanWatch(User user, Content content) {
        if (!user.needsSubscription()) return;
        var subscription = active(user).orElseThrow(() ->
                new AccessDeniedException("Для просмотра нужна подписка. Оформите её кнопкой «Подписка»."));
        if (!subscription.plan().allows(content))
            throw new AccessDeniedException("Тариф «" + subscription.plan().getLabel()
                    + "» не включает сериалы. Перейдите на «" + Plan.PREMIUM.getLabel() + "».");
    }
}
