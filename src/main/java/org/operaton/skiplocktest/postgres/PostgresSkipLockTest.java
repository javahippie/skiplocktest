package org.operaton.skiplocktest.postgres;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.SQLException;

public class PostgresSkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(PostgresSkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        PostgresSkipLockTest test = new PostgresSkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start PostgreSQL Docker container
        try (PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:latest")
                .withDatabaseName("testdb")
                .withUsername("test")
                .withPassword("test")) {

            postgres.start();

            logger.info("PostgreSQL container started");
            logger.info("JDBC URL: {}", postgres.getJdbcUrl());

            runTest(postgres, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

            // Container will be automatically stopped when try-with-resources closes
        }
    }

    @Override
    protected String getCreateTableSQL() {
        return """
            CREATE TABLE Jobs (
                ID SERIAL PRIMARY KEY,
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
