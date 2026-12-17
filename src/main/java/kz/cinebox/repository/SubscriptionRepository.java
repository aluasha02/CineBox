package kz.cinebox.repository;

import kz.cinebox.model.Subscription;
import java.util.Optional;

/** Хранилище подписок. */
public interface SubscriptionRepository {
    /** Последняя оформленная подписка пользователя (может быть уже истёкшей). */
    Optional<Subscription> latest(int userId);
    void add(int userId, Subscription subscription);
}
