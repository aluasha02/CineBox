package kz.cinebox.fake;

import kz.cinebox.model.Subscription;
import kz.cinebox.repository.SubscriptionRepository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Подписки в памяти для тестов. */
public class InMemorySubscriptionRepository implements SubscriptionRepository {
    private final Map<Integer, List<Subscription>> data = new ConcurrentHashMap<>();

    @Override
    public Optional<Subscription> latest(int userId) {
        var list = data.getOrDefault(userId, List.of());
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(list.size() - 1));
    }

    @Override
    public void add(int userId, Subscription s) {
        data.computeIfAbsent(userId, k -> Collections.synchronizedList(new ArrayList<>())).add(s);
    }
}
