package org.operaton.skiplocktest.support;

import org.testcontainers.containers.JdbcDatabaseContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class JdbcSupport {
    public static Connection getJdbcConnectionFromJdbcContainer(JdbcDatabaseContainer<?> container) throws SQLException {
        return DriverManager.getConnection(
                container.getJdbcUrl(),
                container.getUsername(),
                container.getPassword());
    }
}
