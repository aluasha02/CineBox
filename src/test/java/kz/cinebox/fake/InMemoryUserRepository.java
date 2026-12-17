package kz.cinebox.fake;

import kz.cinebox.model.*;
import kz.cinebox.repository.UserRepository;
import java.util.*;

/** Пользователи в памяти для тестов. */
public class InMemoryUserRepository implements UserRepository {
    private final List<Account> accounts = new ArrayList<>();
    private final Set<String> emails = new HashSet<>();

    @Override
    public synchronized Optional<Account> findByName(String name) {
        return accounts.stream().filter(a -> a.user().getName().equals(name)).findFirst();
    }

    @Override
    public synchronized boolean emailTaken(String email) { return emails.contains(email.toLowerCase()); }

    @Override
    public synchronized int count() { return accounts.size(); }

    @Override
    public synchronized User create(String name, String email, String passwordHash, Role role) {
        var user = User.of(accounts.size() + 1, name, role);
        accounts.add(new Account(user, passwordHash));
        emails.add(email.toLowerCase());
        return user;
    }
}
