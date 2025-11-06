package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Configuration for creating an AKS cluster
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AksClusterConfig implements Serializable {
    private String clusterName;
    private String resourceGroupName;
    private String region;
    private String dnsPrefix;
    private int nodeCount;
    private String vmSize;
    private String kubernetesVersion;
}
