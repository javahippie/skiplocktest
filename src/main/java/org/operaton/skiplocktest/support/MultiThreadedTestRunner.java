package org.operaton.skiplocktest.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MultiThreadedTestRunner {
    private static final Logger logger = LoggerFactory.getLogger(MultiThreadedTestRunner.class);

    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final String selectCommand;
    private final String updateCommand;

    public MultiThreadedTestRunner(String jdbcUrl, String username, String password, String selectCommand, String updateCommand) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.selectCommand = selectCommand;
        this.updateCommand = updateCommand;
    }

    public void runTests(int parallelExecutions) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(parallelExecutions);

        for (int i = 0; i < parallelExecutions; i++) {
            final int threadId = i;
            executor.submit(() -> {
                while (true) {
                    int processedCount = executeQuery(threadId);
                    if (processedCount == 0) {
                        // No more rows to process, exit thread
                        break;
                    }
                }
            });
        }

        executor.shutdown();
        executor.awaitTermination(Long.MAX_VALUE, TimeUnit.MILLISECONDS);
        logger.info("All threads completed processing");
    }

    private int executeQuery(int threadId) {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            connection.setAutoCommit(false);

            try {
                List<Integer> selectedIds = new ArrayList<>();

                // Execute SELECT command and collect IDs
                try (PreparedStatement selectStatement = connection.prepareStatement(selectCommand);
                     ResultSet resultSet = selectStatement.executeQuery()) {
                    while (resultSet.next()) {
                        selectedIds.add(resultSet.getInt("ID"));
                    }
                }

                // Execute UPDATE command for each selected ID
                if (!selectedIds.isEmpty()) {
                    try (PreparedStatement updateStatement = connection.prepareStatement(updateCommand)) {
                        for (Integer id : selectedIds) {
                            updateStatement.setInt(1, id);
                            updateStatement.addBatch();
                        }
                        updateStatement.executeBatch();
                    }
                }

                connection.commit();
                logger.info("Thread {} processed {} records", threadId, selectedIds.size());
                return selectedIds.size();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            logger.error("Thread {} failed: {}", threadId, e.getMessage(), e);
            return 0;
        }
    }
}
