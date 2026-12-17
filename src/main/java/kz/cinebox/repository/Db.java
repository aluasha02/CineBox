package kz.cinebox.repository;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/**
 * Обёртка над JDBC: открывает соединение, подставляет параметры
 * в PreparedStatement (защита от SQL-инъекций) и закрывает ресурсы через try-with-resources.
 * Каждый вызов берёт своё соединение, поэтому класс можно безопасно вызывать из разных потоков.
 */
public class Db {
    private final Properties props;

    public Db(Properties props) {
        if (props.getProperty("url") == null)
            throw new IllegalArgumentException("В настройках БД нет параметра url");
        this.props = props;
    }

    /** Читает настройки из файла db.properties. */
    public static Db fromFile(Path file) throws IOException {
        if (!Files.exists(file))
            throw new FileNotFoundException("Не найден файл " + file.toAbsolutePath()
                    + ". Скопируйте db.properties.example в db.properties и впишите пароль PostgreSQL.");
        var props = new Properties();
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        return new Db(props);
    }

    /** Превращает одну строку ResultSet в объект. */
    @FunctionalInterface
    public interface Mapper<T> { T map(ResultSet row) throws SQLException; }

    /** Набор SQL-команд, которые выполняются в одной транзакции. */
    @FunctionalInterface
    public interface Work { void run(Connection c) throws SQLException; }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(props.getProperty("url"), props);
    }

    public <T> List<T> query(String sql, Mapper<T> mapper, Object... args) {
        try (var c = connect(); var s = prepare(c, sql, args); var r = s.executeQuery()) {
            var list = new ArrayList<T>();
            while (r.next()) list.add(mapper.map(r));
            return list;
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    public <T> Optional<T> queryOne(String sql, Mapper<T> mapper, Object... args) {
        var list = query(sql, mapper, args);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /** INSERT / UPDATE / DELETE. Возвращает количество изменённых строк. */
    public int update(String sql, Object... args) {
        try (var c = connect(); var s = prepare(c, sql, args)) {
            return s.executeUpdate();
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** Выполняет несколько команд атомарно: либо все, либо ни одной (rollback при ошибке). */
    public void transaction(Work work) {
        try (var c = connect()) {
            c.setAutoCommit(false);
            try {
                work.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataException(e);
        }
    }

    /** Выполнить команду внутри транзакции. */
    public static int execute(Connection c, String sql, Object... args) throws SQLException {
        try (var s = prepare(c, sql, args)) {
            return s.executeUpdate();
        }
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        var s = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) s.setObject(i + 1, args[i]);
        return s;
    }
}
