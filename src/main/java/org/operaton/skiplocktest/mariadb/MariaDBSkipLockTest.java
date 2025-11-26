package org.operaton.skiplocktest.mariadb;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.MariaDBContainer;

import java.sql.SQLException;

public class MariaDBSkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(MariaDBSkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        MariaDBSkipLockTest test = new MariaDBSkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start MariaDB Docker container with increased lock table size
        try (MariaDBContainer<?> mariadb = new MariaDBContainer<>("mariadb:latest")
                .withDatabaseName("testdb")
                .withUsername("test")
                .withPassword("test")
                .withCommand("--innodb-buffer-pool-size=512M --innodb-lock-wait-timeout=120")) {

            mariadb.start();

            logger.info("MariaDB container started");
            logger.info("JDBC URL: {}", mariadb.getJdbcUrl());

            runTest(mariadb, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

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
