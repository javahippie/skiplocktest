package org.operaton.skiplocktest.oracle;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.OracleContainer;

import java.sql.SQLException;

public class OracleSkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(OracleSkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        OracleSkipLockTest test = new OracleSkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start Oracle Docker container
        try (OracleContainer oracle = new OracleContainer("gvenzl/oracle-xe:latest")
                .withDatabaseName("testdb")
                .withUsername("test")
                .withPassword("test")) {

            oracle.start();

            logger.info("Oracle container started");
            logger.info("JDBC URL: {}", oracle.getJdbcUrl());

            runTest(oracle, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

            // Container will be automatically stopped when try-with-resources closes
        }
    }

    @Override
    protected String getCreateTableSQL() {
        return """
            CREATE TABLE Jobs (
                ID NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                CREATION_TIME TIMESTAMP NOT NULL,
                STATUS VARCHAR2(50) NOT NULL
            )
            """;
    }

    @Override
    protected String getSelectSQL(int batchSize) {
        return """
            SELECT ID FROM Jobs
            WHERE STATUS = 'OPEN'
            AND ROWNUM <= %d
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
