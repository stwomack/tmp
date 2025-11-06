package com.example.temporal.config;

import com.example.temporal.activity.*;
import com.example.temporal.workflow.InfrastructureProvisioningWorkflow;
import com.example.temporal.workflow.InfrastructureProvisioningWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration for Temporal client and workers
 */
@Configuration
public class TemporalConfig {

    private static final Logger logger = LoggerFactory.getLogger(TemporalConfig.class);

    @Value("${temporal.service.host:localhost}")
    private String temporalServiceHost;

    @Value("${temporal.service.port:7233}")
    private int temporalServicePort;

    @Value("${temporal.namespace:default}")
    private String temporalNamespace;

    @Value("${temporal.task-queue:infrastructure-provisioning}")
    private String taskQueue;

    /**
     * Creates the Temporal service stub for connecting to Temporal server
     */
    @Bean
    public WorkflowServiceStubs workflowServiceStubs() {
        logger.info("Connecting to Temporal service at {}:{}", temporalServiceHost, temporalServicePort);

        WorkflowServiceStubsOptions options = WorkflowServiceStubsOptions.newBuilder()
                .setTarget(temporalServiceHost + ":" + temporalServicePort)
                .build();

        return WorkflowServiceStubs.newServiceStubs(options);
    }

    /**
     * Creates the Temporal workflow client
     */
    @Bean
    public WorkflowClient workflowClient(WorkflowServiceStubs serviceStubs) {
        logger.info("Creating Temporal workflow client for namespace: {}", temporalNamespace);

        WorkflowClientOptions options = WorkflowClientOptions.newBuilder()
                .setNamespace(temporalNamespace)
                .build();

        return WorkflowClient.newInstance(serviceStubs, options);
    }

    /**
     * Creates the worker factory for registering workers
     */
    @Bean
    public WorkerFactory workerFactory(WorkflowClient workflowClient) {
        return WorkerFactory.newInstance(workflowClient);
    }

    /**
     * Creates and configures the infrastructure provisioning worker
     */
    @Bean
    public Worker infrastructureWorker(
            WorkerFactory workerFactory,
            AksProvisioningActivities aksActivities,
            CosmosDbProvisioningActivities cosmosActivities,
            DatabaseSchemaActivities schemaActivities,
            DatabaseBackupActivities backupActivities) {

        logger.info("Creating infrastructure provisioning worker for task queue: {}", taskQueue);

        Worker worker = workerFactory.newWorker(taskQueue);

        // Register workflow implementation
        worker.registerWorkflowImplementationTypes(InfrastructureProvisioningWorkflowImpl.class);

        // Register activity implementations
        worker.registerActivitiesImplementations(
                aksActivities,
                cosmosActivities,
                schemaActivities,
                backupActivities
        );

        logger.info("Worker configured with workflow and activity implementations");

        return worker;
    }

    /**
     * Returns the task queue name for use by clients
     */
    @Bean
    public String taskQueue() {
        return taskQueue;
    }
}
