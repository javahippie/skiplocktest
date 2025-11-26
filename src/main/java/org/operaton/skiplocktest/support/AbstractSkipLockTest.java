package org.operaton.skiplocktest.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.JdbcDatabaseContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public abstract class AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(AbstractSkipLockTest.class);

    protected Connection getJdbcConnectionFromJdbcContainer(JdbcDatabaseContainer<?> container) throws SQLException {
        return DriverManager.getConnection(
                container.getJdbcUrl(),
                container.getUsername(),
                container.getPassword());
    }

    protected void createJobsTable(JdbcDatabaseContainer<?> container) throws SQLException {
        logger.info("Creating Jobs table...");
        try (Connection connection = getJdbcConnectionFromJdbcContainer(container);
             Statement statement = connection.createStatement()) {

            String createTableSQL = getCreateTableSQL();
            statement.execute(createTableSQL);
            logger.info("Jobs table created successfully");
        }
    }

    protected void insertJobs(JdbcDatabaseContainer<?> container, int jobCount) throws SQLException {
        logger.info("Inserting {} job entries...", jobCount);
        try (Connection connection = getJdbcConnectionFromJdbcContainer(container)) {
            connection.setAutoCommit(false);

            String insertSQL = "INSERT INTO Jobs (CREATION_TIME, STATUS) VALUES (CURRENT_TIMESTAMP, 'OPEN')";

            try (Statement statement = connection.createStatement()) {
                for (int i = 0; i < jobCount; i++) {
                    statement.addBatch(insertSQL);

                    // Execute batch every 10,000 records to avoid memory issues
                    if (i % 10_000 == 0 && i > 0) {
                        statement.executeBatch();
                        connection.commit();
                        logger.info("Inserted {} records...", i);
                    }
                }

                // Execute remaining batch
                statement.executeBatch();
                connection.commit();
                logger.info("Successfully inserted {} job entries", jobCount);
            }
        }
    }

    protected void runSkipLockTest(JdbcDatabaseContainer<?> container, int threadCount, int batchSize) throws InterruptedException {
        logger.info("Starting multi-threaded test runner...");

        String selectSQL = getSelectSQL(batchSize);
        String updateSQL = getUpdateSQL();

        MultiThreadedTestRunner runner = new MultiThreadedTestRunner(
            container.getJdbcUrl(),
            container.getUsername(),
            container.getPassword(),
            selectSQL,
            updateSQL
        );

        logger.info("Waiting for multi-threaded test to complete...");
        runner.runTests(threadCount);

        logger.info("Multi-threaded test completed");
    }

    protected void runTest(JdbcDatabaseContainer<?> container, int jobCount, int threadCount, int batchSize)
            throws SQLException, InterruptedException {
        // Create Jobs table
        createJobsTable(container);

        // Fill table with jobs
        insertJobs(container, jobCount);

        // Run multi-threaded test with SELECT FOR UPDATE SKIP LOCKED
        runSkipLockTest(container, threadCount, batchSize);
    }

    protected abstract String getCreateTableSQL();

    protected abstract String getSelectSQL(int batchSize);

    protected abstract String getUpdateSQL();
}
