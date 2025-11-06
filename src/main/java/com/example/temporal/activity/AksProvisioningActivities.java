package com.example.temporal.activity;

import com.example.temporal.model.AksClusterConfig;
import com.example.temporal.model.AksClusterResult;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Activities for AKS cluster provisioning
 */
@ActivityInterface
public interface AksProvisioningActivities {

    /**
     * Creates and configures an AKS cluster
     *
     * @param config AKS cluster configuration
     * @return Result containing cluster details
     */
    @ActivityMethod
    AksClusterResult createAksCluster(AksClusterConfig config);

    /**
     * Validates that the AKS cluster is running and healthy
     *
     * @param clusterId The cluster ID to validate
     * @return true if cluster is healthy
     */
    @ActivityMethod
    boolean validateAksCluster(String clusterId);
}
