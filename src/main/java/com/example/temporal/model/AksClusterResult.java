package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * Result of AKS cluster provisioning
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AksClusterResult implements Serializable {
    private String clusterId;
    private String clusterName;
    private String fqdn;
    private String provisioningState;
    private Instant createdAt;
    private String kubeConfigContext;
}
