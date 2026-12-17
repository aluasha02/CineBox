package kz.cinebox.repository;

import kz.cinebox.model.*;
import java.util.Optional;

/** Реализация UserRepository на JDBC + PostgreSQL. */
public class JdbcUserRepository implements UserRepository {
    private final Db db;

    public JdbcUserRepository(Db db) { this.db = db; }

    @Override
    public Optional<Account> findByName(String name) {
        return db.queryOne("SELECT id, username, role, password_hash FROM users WHERE username = ?",
                r -> new Account(User.of(r.getInt("id"), r.getString("username"), Role.valueOf(r.getString("role"))),
                        r.getString("password_hash")), name);
    }

    @Override
    public boolean emailTaken(String email) {
        return db.queryOne("SELECT 1 FROM users WHERE lower(email) = lower(?)", r -> r.getInt(1), email).isPresent();
    }

    @Override
    public int count() {
        return db.queryOne("SELECT COUNT(*) FROM users", r -> r.getInt(1)).orElse(0);
    }

    @Override
    public User create(String name, String email, String passwordHash, Role role) {
        int id = db.queryOne("""
            INSERT INTO users(username, email, password_hash, role) VALUES (?, ?, ?, ?) RETURNING id""",
            r -> r.getInt(1), name, email, passwordHash, role.name()).orElseThrow();
        return User.of(id, name, role);
    }
}
