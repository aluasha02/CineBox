package kz.cinebox.repository;

import java.sql.SQLException;

/** Ошибка работы с БД. Непроверяемое исключение, чтобы не тащить SQLException через все слои. */
public class DataException extends RuntimeException {

    public DataException(SQLException cause) {
        super(describe(cause), cause);
    }

    /** Понятный текст по коду ошибки PostgreSQL (SQLSTATE). */
    private static String describe(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        return switch (state) {
            case "23505" -> "Такая запись уже существует";
            case "23503" -> "Запись связана с другими данными";
            case "23514" -> "Данные не прошли проверку в базе";
            case "28P01" -> "Неверный пароль PostgreSQL в файле db.properties";
            case "3D000" -> "База данных cinebox не найдена. Создайте её и выполните schema.sql";
            case "08001", "08006" -> "Нет связи с PostgreSQL. Проверьте, что сервер запущен";
            default -> "Ошибка базы данных: " + e.getMessage();
        };
    }
}
