package com.example.temporal.activity;

import com.example.temporal.model.CosmosDbConfig;
import com.example.temporal.model.CosmosDbResult;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Activities for Cosmos DB for PostgreSQL provisioning
 */
@ActivityInterface
public interface CosmosDbProvisioningActivities {

    /**
     * Creates a Cosmos DB for PostgreSQL instance
     *
     * @param config Database configuration
     * @return Result containing database details
     */
    @ActivityMethod
    CosmosDbResult createCosmosDb(CosmosDbConfig config);

    /**
     * Configures firewall rules to allow access to the database
     *
     * @param serverId The server ID
     * @param allowedIpRanges IP ranges to allow
     */
    @ActivityMethod
    void configureFirewallRules(String serverId, String allowedIpRanges);

    /**
     * Validates that the database is accessible
     *
     * @param connectionString Connection string to test
     * @return true if database is accessible
     */
    @ActivityMethod
    boolean validateDatabaseConnection(String connectionString);
}
