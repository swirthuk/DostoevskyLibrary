package com.dostoevsky.library.util;

import com.dostoevsky.library.config.DatabaseConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Подключение к БД и поддержка транзакций.
 *
 * <p>Каждый вызов {@link #getConnection()} создаёт отдельное соединение.
 * Для операций, меняющих несколько таблиц (выдача, возврат), используйте
 * {@link #inTransaction(SqlWork)}.</p>
 */
public final class DBUtil {

    /** Работа, выполняемая в рамках одной транзакции. */
    @FunctionalInterface
    public interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }

    private DBUtil() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                DatabaseConfig.getUrl(),
                DatabaseConfig.getUser(),
                DatabaseConfig.getPassword());
    }

    /**
     * Выполняет работу в транзакции: при успехе — commit, при ошибке — rollback.
     * Ошибки бизнес-логики (RuntimeException) тоже откатывают транзакцию.
     */
    public static <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
