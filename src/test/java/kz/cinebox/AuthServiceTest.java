package kz.cinebox;

import kz.cinebox.fake.InMemoryUserRepository;
import kz.cinebox.model.*;
import kz.cinebox.service.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Регистрация, вход и хеширование паролей")
class AuthServiceTest {
    private AuthService auth;

    @BeforeEach
    void setUp() {
        auth = new AuthService(new InMemoryUserRepository());
    }

    @Test @DisplayName("Пароль хранится как хеш с солью и проверяется")
    void passwordHash() {
        String h1 = Passwords.hash("secret1");
        String h2 = Passwords.hash("secret1");
        assertNotEquals("secret1", h1);
        assertNotEquals(h1, h2);   // разная соль — разные хеши
        assertTrue(Passwords.matches("secret1", h1));
        assertFalse(Passwords.matches("wrong", h1));
    }

    @Test @DisplayName("Первый пользователь — администратор, следующие — зрители")
    void firstUserIsAdmin() {
        assertEquals(Role.ADMIN, auth.register("admin", "a@mail.kz", "secret1").getRole());
        assertEquals(Role.VIEWER, auth.register("viewer", "v@mail.kz", "secret1").getRole());
    }

    @Test @DisplayName("Вход с верным паролем возвращает пользователя")
    void loginSuccess() {
        auth.register("user", "u@mail.kz", "secret1");
        assertEquals("user", auth.login("user", "secret1").getName());
    }

    @Test @DisplayName("Вход с неверным паролем или логином запрещён")
    void loginFails() {
        auth.register("user", "u@mail.kz", "secret1");
        assertThrows(IllegalArgumentException.class, () -> auth.login("user", "bad"));
        assertThrows(IllegalArgumentException.class, () -> auth.login("nobody", "secret1"));
    }

    @Test @DisplayName("Регистрация проверяет логин, email, пароль и повторы")
    void registerValidation() {
        assertThrows(IllegalArgumentException.class, () -> auth.register("ab", "a@mail.kz", "secret1"));
        assertThrows(IllegalArgumentException.class, () -> auth.register("user", "not-an-email", "secret1"));
        assertThrows(IllegalArgumentException.class, () -> auth.register("user", "a@mail.kz", "123"));
        auth.register("user", "a@mail.kz", "secret1");
        assertThrows(IllegalArgumentException.class, () -> auth.register("user", "b@mail.kz", "secret1"));
        assertThrows(IllegalArgumentException.class, () -> auth.register("other", "A@mail.kz", "secret1"));
    }
}
