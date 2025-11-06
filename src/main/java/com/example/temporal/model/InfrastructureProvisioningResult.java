package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * Result of the complete infrastructure provisioning workflow
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InfrastructureProvisioningResult implements Serializable {
    private String workflowId;
    private AksClusterResult aksCluster;
    private CosmosDbResult primaryDatabase;
    private CosmosDbResult backupDatabase;
    private boolean schemaCreated;
    private boolean dataSeeded;
    private boolean backupCompleted;
    private Instant startTime;
    private Instant endTime;
    private String status;
}
