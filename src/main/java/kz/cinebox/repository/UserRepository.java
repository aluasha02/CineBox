package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.util.Optional;

/** Хранилище пользователей. */
public interface UserRepository {
    /** Пользователь вместе с хешем пароля (хеш нужен только для проверки входа). */
    record Account(User user, String passwordHash) {}

    Optional<Account> findByName(String name);
    boolean emailTaken(String email);
    int count();
    User create(String name, String email, String passwordHash, Role role);
}
