package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Input parameters for the infrastructure provisioning workflow
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InfrastructureProvisioningInput implements Serializable {
    private String projectName;
    private String environment;
    private AksClusterConfig aksConfig;
    private CosmosDbConfig primaryDbConfig;
    private CosmosDbConfig backupDbConfig;
    private String databaseName;
}
