package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Configuration for creating a Cosmos DB for PostgreSQL instance
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CosmosDbConfig implements Serializable {
    private String serverName;
    private String resourceGroupName;
    private String region;
    private String administratorLogin;
    private String administratorPassword;
    private String coordinatorVCores;
    private String coordinatorStorageQuotaInMb;
    private boolean enableHa;
    private String postgresqlVersion;
}
