package org.operaton.skiplocktest.sqlserver;

import org.operaton.skiplocktest.support.AbstractSkipLockTest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.MSSQLServerContainer;

import java.sql.SQLException;

public class SQLServerSkipLockTest extends AbstractSkipLockTest {
    private static final Logger logger = LoggerFactory.getLogger(SQLServerSkipLockTest.class);

    private static final int JOB_COUNT = 500_000;
    private static final int THREAD_COUNT = 10;
    private static final int BATCH_SIZE = 1000;

    public static void main(String[] args) throws SQLException, InterruptedException {
        SQLServerSkipLockTest test = new SQLServerSkipLockTest();
        test.run();
    }

    public void run() throws SQLException, InterruptedException {
        // Start SQL Server Docker container
        try (MSSQLServerContainer<?> sqlserver = new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2022-latest")
                .acceptLicense()) {

            sqlserver.start();

            logger.info("SQL Server container started");
            logger.info("JDBC URL: {}", sqlserver.getJdbcUrl());

            runTest(sqlserver, JOB_COUNT, THREAD_COUNT, BATCH_SIZE);

            // Container will be automatically stopped when try-with-resources closes
        }
    }

    @Override
    protected String getCreateTableSQL() {
        return """
            CREATE TABLE Jobs (
                ID INT IDENTITY(1,1) PRIMARY KEY,
                CREATION_TIME DATETIME2 NOT NULL,
                STATUS VARCHAR(50) NOT NULL
            )
            """;
    }

    @Override
    protected String getSelectSQL(int batchSize) {
        return """
            SELECT TOP %d ID FROM Jobs WITH (UPDLOCK, READPAST)
            WHERE STATUS = 'OPEN'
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
