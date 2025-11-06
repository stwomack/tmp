package com.example.temporal.config;

import io.temporal.worker.WorkerFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Auto-starts Temporal workers when the application starts.
 * Can be disabled with temporal.worker.auto-start=false
 */
@Component
@ConditionalOnProperty(name = "temporal.worker.auto-start", havingValue = "true", matchIfMissing = true)
public class TemporalWorkerAutoStart {

    private static final Logger logger = LoggerFactory.getLogger(TemporalWorkerAutoStart.class);

    @Autowired
    private WorkerFactory workerFactory;

    @PostConstruct
    public void startWorkers() {
        logger.info("Starting Temporal workers...");
        workerFactory.start();
        logger.info("Temporal workers started successfully");
    }

    @PreDestroy
    public void shutdownWorkers() {
        logger.info("Shutting down Temporal workers...");
        workerFactory.shutdown();
        logger.info("Temporal workers shut down successfully");
    }
}
