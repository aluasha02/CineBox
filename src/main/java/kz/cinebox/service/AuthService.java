package kz.cinebox.service;

import kz.cinebox.model.*;
import kz.cinebox.repository.UserRepository;
import java.util.regex.Pattern;

/** Регистрация и вход. Пароли хранятся только в виде хеша (класс Passwords). */
public class AuthService {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private final UserRepository users;

    public AuthService(UserRepository users) { this.users = users; }

    public User login(String name, String password) {
        var account = users.findByName(name == null ? "" : name.trim())
                .filter(a -> Passwords.matches(password, a.passwordHash()))
                .orElseThrow(() -> new IllegalArgumentException("Неверный логин или пароль"));
        return account.user();
    }

    /** Первый зарегистрированный пользователь становится администратором. */
    public User register(String name, String email, String password) {
        name = name == null ? "" : name.trim();
        email = email == null ? "" : email.trim();
        if (name.length() < 3 || name.length() > 50)
            throw new IllegalArgumentException("Логин должен быть от 3 до 50 символов");
        if (!EMAIL.matcher(email).matches() || email.length() > 100)
            throw new IllegalArgumentException("Введите корректный email");
        if (password == null || password.length() < 6)
            throw new IllegalArgumentException("Пароль должен быть не короче 6 символов");
        if (users.findByName(name).isPresent())
            throw new IllegalArgumentException("Логин «" + name + "» уже занят");
        if (users.emailTaken(email))
            throw new IllegalArgumentException("Этот email уже зарегистрирован");
        Role role = users.count() == 0 ? Role.ADMIN : Role.VIEWER;
        return users.create(name, email, Passwords.hash(password), role);
    }
}
