package com.example.temporal.workflow;

import com.example.temporal.model.InfrastructureProvisioningInput;
import com.example.temporal.model.InfrastructureProvisioningResult;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/**
 * Workflow interface for multi-step Azure infrastructure provisioning
 */
@WorkflowInterface
public interface InfrastructureProvisioningWorkflow {

    /**
     * Provisions complete infrastructure including:
     * 1. AKS cluster
     * 2. Primary Cosmos DB for PostgreSQL with schema and data
     * 3. Backup Cosmos DB for PostgreSQL as replica of primary
     *
     * @param input Configuration for all infrastructure components
     * @return Result containing details of all provisioned resources
     */
    @WorkflowMethod
    InfrastructureProvisioningResult provisionInfrastructure(InfrastructureProvisioningInput input);
}
