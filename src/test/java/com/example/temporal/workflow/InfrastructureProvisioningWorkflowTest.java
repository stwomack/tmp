package com.example.temporal.workflow;

import com.example.temporal.activity.*;
import com.example.temporal.model.*;
import io.temporal.client.WorkflowOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.testing.TestWorkflowExtension;
import io.temporal.worker.Worker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit test for InfrastructureProvisioningWorkflow using Temporal test framework
 */
class InfrastructureProvisioningWorkflowTest {

    @RegisterExtension
    public static final TestWorkflowExtension testWorkflowExtension = TestWorkflowExtension.newBuilder()
            .setWorkflowTypes(InfrastructureProvisioningWorkflowImpl.class)
            .setDoNotStart(true)
            .build();

    @Test
    void testSuccessfulProvisioning() {
        TestWorkflowEnvironment testEnv = testWorkflowExtension.getTestEnvironment();
        Worker worker = testEnv.newWorker("test-task-queue");
        worker.registerWorkflowImplementationTypes(InfrastructureProvisioningWorkflowImpl.class);

        // Mock activities
        AksProvisioningActivities aksActivities = mock(AksProvisioningActivities.class);
        CosmosDbProvisioningActivities cosmosActivities = mock(CosmosDbProvisioningActivities.class);
        DatabaseSchemaActivities schemaActivities = mock(DatabaseSchemaActivities.class);
        DatabaseBackupActivities backupActivities = mock(DatabaseBackupActivities.class);

        // Configure mock responses
        when(aksActivities.createAksCluster(any())).thenReturn(
                AksClusterResult.builder()
                        .clusterId("test-cluster-id")
                        .clusterName("test-cluster")
                        .fqdn("test.cluster.com")
                        .provisioningState("Succeeded")
                        .build()
        );

        when(aksActivities.validateAksCluster(any())).thenReturn(true);

        when(cosmosActivities.createCosmosDb(any())).thenReturn(
                CosmosDbResult.builder()
                        .serverId("test-db-id")
                        .serverName("test-db")
                        .fullyQualifiedDomainName("test.db.com")
                        .provisioningState("Succeeded")
                        .connectionString("jdbc:postgresql://test")
                        .build()
        );

        when(cosmosActivities.validateDatabaseConnection(any())).thenReturn(true);
        when(schemaActivities.validateSchema(any(), any())).thenReturn(true);
        when(schemaActivities.seedData(any())).thenReturn(100);
        when(backupActivities.backupDatabase(any())).thenReturn("backup-123");
        when(backupActivities.validateBackup(any(), any(), any())).thenReturn(true);

        worker.registerActivitiesImplementations(
                aksActivities,
                cosmosActivities,
                schemaActivities,
                backupActivities
        );

        testEnv.start();

        // Create workflow stub
        InfrastructureProvisioningWorkflow workflow =
                testEnv.getWorkflowClient().newWorkflowStub(
                        InfrastructureProvisioningWorkflow.class,
                        WorkflowOptions.newBuilder()
                                .setTaskQueue("test-task-queue")
                                .build()
                );

        // Create test input
        InfrastructureProvisioningInput input = InfrastructureProvisioningInput.builder()
                .projectName("test-project")
                .environment("test")
                .databaseName("testdb")
                .aksConfig(AksClusterConfig.builder()
                        .clusterName("test-cluster")
                        .resourceGroupName("test-rg")
                        .region("eastus")
                        .dnsPrefix("test")
                        .nodeCount(3)
                        .vmSize("Standard_DS2_v2")
                        .build())
                .primaryDbConfig(CosmosDbConfig.builder()
                        .serverName("test-primary")
                        .resourceGroupName("test-rg")
                        .region("eastus")
                        .administratorLogin("admin")
                        .administratorPassword("password")
                        .build())
                .backupDbConfig(CosmosDbConfig.builder()
                        .serverName("test-backup")
                        .resourceGroupName("test-rg")
                        .region("westus")
                        .administratorLogin("admin")
                        .administratorPassword("password")
                        .build())
                .build();

        // Execute workflow
        InfrastructureProvisioningResult result = workflow.provisionInfrastructure(input);

        // Verify results
        assertNotNull(result);
        assertEquals("SUCCESS", result.getStatus());
        assertNotNull(result.getAksCluster());
        assertNotNull(result.getPrimaryDatabase());
        assertNotNull(result.getBackupDatabase());
        assertTrue(result.isSchemaCreated());
        assertTrue(result.isDataSeeded());
        assertTrue(result.isBackupCompleted());
    }
}
