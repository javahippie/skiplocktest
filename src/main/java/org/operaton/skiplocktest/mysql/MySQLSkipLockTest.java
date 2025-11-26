package org.operaton.skiplocktest.mysql;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.MySQLContainer;

import java.sql.SQLException;

public class MySQLSkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(MySQLSkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        MySQLSkipLockTest test = new MySQLSkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start MySQL Docker container
        try (MySQLContainer<?> mysql = new MySQLContainer<>("mysql:latest")
                .withDatabaseName("testdb")
                .withUsername("test")
                .withPassword("test")) {

            mysql.start();

            logger.info("MySQL container started");
            logger.info("JDBC URL: {}", mysql.getJdbcUrl());

            runTest(mysql, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

            // Container will be automatically stopped when try-with-resources closes
        }
    }

    @Override
    protected String getCreateTableSQL() {
        return """
            CREATE TABLE Jobs (
                ID INT AUTO_INCREMENT PRIMARY KEY,
                CREATION_TIME TIMESTAMP NOT NULL,
                STATUS VARCHAR(50) NOT NULL
            )
            """;
    }

    @Override
    protected String getSelectSQL(int batchSize) {
        return """
            SELECT ID FROM Jobs
            WHERE STATUS = 'OPEN'
            LIMIT %d
            FOR UPDATE SKIP LOCKED
            """.formatted(batchSize);
    }

    @Override
    protected String getUpdateSQL() {
        return """
            UPDATE Jobs
            SET STATUS = 'PROCESSED'
            WHERE ID = ?
            """;
    }
}
