package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * Result of Cosmos DB provisioning
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CosmosDbResult implements Serializable {
    private String serverId;
    private String serverName;
    private String fullyQualifiedDomainName;
    private String provisioningState;
    private Instant createdAt;
    private String connectionString;
}
