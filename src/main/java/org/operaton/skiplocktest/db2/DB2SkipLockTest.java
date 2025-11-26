package org.operaton.skiplocktest.db2;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.Db2Container;

import java.sql.SQLException;

public class DB2SkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(DB2SkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        DB2SkipLockTest test = new DB2SkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start DB2 Docker container
        try (Db2Container db2 = new Db2Container("icr.io/db2_community/db2:latest")
                .acceptLicense()) {

            db2.start();

            logger.info("DB2 container started");
            logger.info("JDBC URL: {}", db2.getJdbcUrl());

            runTest(db2, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

            // Container will be automatically stopped when try-with-resources closes
        }
    }

    @Override
    protected String getCreateTableSQL() {
        return """
            CREATE TABLE Jobs (
                ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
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
            FETCH FIRST %d ROWS ONLY
            FOR UPDATE SKIP LOCKED DATA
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
