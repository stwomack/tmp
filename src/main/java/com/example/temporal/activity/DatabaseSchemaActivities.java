package com.example.temporal.activity;

import com.example.temporal.model.DatabaseSchemaConfig;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Activities for database schema and data management
 */
@ActivityInterface
public interface DatabaseSchemaActivities {

    /**
     * Creates database schema (tables, indexes, etc.)
     *
     * @param config Schema configuration
     */
    @ActivityMethod
    void createSchema(DatabaseSchemaConfig config);

    /**
     * Seeds database with initial data
     *
     * @param config Data seeding configuration
     * @return Number of records inserted
     */
    @ActivityMethod
    int seedData(DatabaseSchemaConfig config);

    /**
     * Validates that schema was created successfully
     *
     * @param connectionString Connection string
     * @param databaseName Database name
     * @return true if schema exists
     */
    @ActivityMethod
    boolean validateSchema(String connectionString, String databaseName);
}
