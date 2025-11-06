package com.example.temporal.client;

import com.example.temporal.model.*;
import com.example.temporal.workflow.InfrastructureProvisioningWorkflow;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Client service for starting infrastructure provisioning workflows
 */
@Service
public class InfrastructureProvisioningClient {

    private static final Logger logger = LoggerFactory.getLogger(InfrastructureProvisioningClient.class);

    @Autowired
    private WorkflowClient workflowClient;

    @Value("${temporal.task-queue:infrastructure-provisioning}")
    private String taskQueue;

    /**
     * Starts an infrastructure provisioning workflow
     *
     * @param input Workflow input configuration
     * @return Workflow ID
     */
    public String startProvisioning(InfrastructureProvisioningInput input) {
        String workflowId = "infrastructure-" + input.getProjectName() + "-" + UUID.randomUUID();

        logger.info("Starting infrastructure provisioning workflow: {}", workflowId);

        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setWorkflowId(workflowId)
                .setTaskQueue(taskQueue)
                .build();

        InfrastructureProvisioningWorkflow workflow =
                workflowClient.newWorkflowStub(InfrastructureProvisioningWorkflow.class, options);

        // Start workflow asynchronously
        WorkflowClient.start(workflow::provisionInfrastructure, input);

        logger.info("Workflow started successfully: {}", workflowId);
        return workflowId;
    }

    /**
     * Starts an infrastructure provisioning workflow and waits for the result
     *
     * @param input Workflow input configuration
     * @return Workflow result
     */
    public InfrastructureProvisioningResult startAndWaitForProvisioning(InfrastructureProvisioningInput input) {
        String workflowId = "infrastructure-" + input.getProjectName() + "-" + UUID.randomUUID();

        logger.info("Starting infrastructure provisioning workflow (sync): {}", workflowId);

        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setWorkflowId(workflowId)
                .setTaskQueue(taskQueue)
                .build();

        InfrastructureProvisioningWorkflow workflow =
                workflowClient.newWorkflowStub(InfrastructureProvisioningWorkflow.class, options);

        // Execute workflow synchronously
        InfrastructureProvisioningResult result = workflow.provisionInfrastructure(input);

        logger.info("Workflow completed successfully: {}", workflowId);
        return result;
    }

    /**
     * Gets the status/result of a running or completed workflow
     *
     * @param workflowId The workflow ID
     * @return Workflow result
     */
    public InfrastructureProvisioningResult getWorkflowResult(String workflowId) {
        logger.info("Getting result for workflow: {}", workflowId);

        InfrastructureProvisioningWorkflow workflow =
                workflowClient.newWorkflowStub(InfrastructureProvisioningWorkflow.class, workflowId);

        return workflow.provisionInfrastructure(null);
    }

    /**
     * Creates a sample input for testing
     */
    public InfrastructureProvisioningInput createSampleInput(String projectName, String environment) {
        return InfrastructureProvisioningInput.builder()
                .projectName(projectName)
                .environment(environment)
                .databaseName("appdb")
                .aksConfig(AksClusterConfig.builder()
                        .clusterName(projectName + "-aks-" + environment)
                        .resourceGroupName(projectName + "-rg-" + environment)
                        .region("eastus")
                        .dnsPrefix(projectName + "-" + environment)
                        .nodeCount(3)
                        .vmSize("Standard_DS2_v2")
                        .kubernetesVersion("1.27.0")
                        .build())
                .primaryDbConfig(CosmosDbConfig.builder()
                        .serverName(projectName + "-cosmosdb-primary-" + environment)
                        .resourceGroupName(projectName + "-rg-" + environment)
                        .region("eastus")
                        .administratorLogin("dbadmin")
                        .administratorPassword("P@ssw0rd123!")
                        .coordinatorVCores("4")
                        .coordinatorStorageQuotaInMb("131072")
                        .enableHa(true)
                        .postgresqlVersion("15")
                        .build())
                .backupDbConfig(CosmosDbConfig.builder()
                        .serverName(projectName + "-cosmosdb-backup-" + environment)
                        .resourceGroupName(projectName + "-rg-" + environment)
                        .region("westus")
                        .administratorLogin("dbadmin")
                        .administratorPassword("P@ssw0rd123!")
                        .coordinatorVCores("4")
                        .coordinatorStorageQuotaInMb("131072")
                        .enableHa(false)
                        .postgresqlVersion("15")
                        .build())
                .build();
    }
}
