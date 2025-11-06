package com.example.temporal.workflow;

import com.example.temporal.activity.*;
import com.example.temporal.model.*;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import org.slf4j.Logger;

import java.time.Duration;
import java.time.Instant;

/**
 * Implementation of the infrastructure provisioning workflow.
 * This workflow orchestrates the creation of:
 * 1. AKS cluster
 * 2. Primary Cosmos DB with schema and data
 * 3. Backup Cosmos DB as a replica
 */
public class InfrastructureProvisioningWorkflowImpl implements InfrastructureProvisioningWorkflow {

    private static final Logger logger = Workflow.getLogger(InfrastructureProvisioningWorkflowImpl.class);

    // Configure activity options with retries for resilience
    private final ActivityOptions defaultActivityOptions = ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(30))
            .setRetryOptions(RetryOptions.newBuilder()
                    .setInitialInterval(Duration.ofSeconds(1))
                    .setMaximumInterval(Duration.ofMinutes(1))
                    .setBackoffCoefficient(2.0)
                    .setMaximumAttempts(5)
                    .build())
            .build();

    // Long-running activity options for resource provisioning
    private final ActivityOptions longRunningActivityOptions = ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofHours(1))
            .setHeartbeatTimeout(Duration.ofMinutes(5))
            .setRetryOptions(RetryOptions.newBuilder()
                    .setInitialInterval(Duration.ofSeconds(5))
                    .setMaximumInterval(Duration.ofMinutes(5))
                    .setBackoffCoefficient(2.0)
                    .setMaximumAttempts(3)
                    .build())
            .build();

    // Create activity stubs
    private final AksProvisioningActivities aksActivities =
            Workflow.newActivityStub(AksProvisioningActivities.class, longRunningActivityOptions);

    private final CosmosDbProvisioningActivities cosmosActivities =
            Workflow.newActivityStub(CosmosDbProvisioningActivities.class, longRunningActivityOptions);

    private final DatabaseSchemaActivities schemaActivities =
            Workflow.newActivityStub(DatabaseSchemaActivities.class, defaultActivityOptions);

    private final DatabaseBackupActivities backupActivities =
            Workflow.newActivityStub(DatabaseBackupActivities.class, longRunningActivityOptions);

    @Override
    public InfrastructureProvisioningResult provisionInfrastructure(InfrastructureProvisioningInput input) {
        Instant startTime = Instant.ofEpochMilli(Workflow.currentTimeMillis());
        logger.info("Starting infrastructure provisioning for project: {} environment: {}",
                input.getProjectName(), input.getEnvironment());

        InfrastructureProvisioningResult.InfrastructureProvisioningResultBuilder resultBuilder =
                InfrastructureProvisioningResult.builder()
                        .workflowId(Workflow.getInfo().getWorkflowId())
                        .startTime(startTime);

        try {
            // Step 1: Provision AKS Cluster
            logger.info("Step 1: Provisioning AKS cluster: {}", input.getAksConfig().getClusterName());
            AksClusterResult aksResult = aksActivities.createAksCluster(input.getAksConfig());
            resultBuilder.aksCluster(aksResult);
            logger.info("AKS cluster created successfully: {}", aksResult.getClusterId());

            // Step 1.1: Validate AKS cluster
            boolean aksValid = aksActivities.validateAksCluster(aksResult.getClusterId());
            if (!aksValid) {
                throw new RuntimeException("AKS cluster validation failed");
            }
            logger.info("AKS cluster validated successfully");

            // Step 2: Provision Primary Cosmos DB
            logger.info("Step 2: Provisioning primary Cosmos DB: {}", input.getPrimaryDbConfig().getServerName());
            CosmosDbResult primaryDbResult = cosmosActivities.createCosmosDb(input.getPrimaryDbConfig());
            resultBuilder.primaryDatabase(primaryDbResult);
            logger.info("Primary Cosmos DB created successfully: {}", primaryDbResult.getServerId());

            // Step 2.1: Configure firewall rules for primary DB
            cosmosActivities.configureFirewallRules(primaryDbResult.getServerId(), "0.0.0.0-255.255.255.255");
            logger.info("Firewall rules configured for primary database");

            // Step 2.2: Validate primary DB connection
            boolean primaryDbValid = cosmosActivities.validateDatabaseConnection(primaryDbResult.getConnectionString());
            if (!primaryDbValid) {
                throw new RuntimeException("Primary database connection validation failed");
            }
            logger.info("Primary database connection validated");

            // Step 3: Create database schema
            logger.info("Step 3: Creating database schema");
            DatabaseSchemaConfig schemaConfig = DatabaseSchemaConfig.builder()
                    .databaseName(input.getDatabaseName())
                    .connectionString(primaryDbResult.getConnectionString())
                    .schemaScript(getDefaultSchemaScript())
                    .seedDataScript(getDefaultSeedDataScript())
                    .build();

            schemaActivities.createSchema(schemaConfig);
            resultBuilder.schemaCreated(true);
            logger.info("Database schema created successfully");

            // Step 3.1: Validate schema creation
            boolean schemaValid = schemaActivities.validateSchema(
                    primaryDbResult.getConnectionString(),
                    input.getDatabaseName()
            );
            if (!schemaValid) {
                throw new RuntimeException("Schema validation failed");
            }

            // Step 4: Seed data
            logger.info("Step 4: Seeding database with initial data");
            int recordsInserted = schemaActivities.seedData(schemaConfig);
            resultBuilder.dataSeeded(true);
            logger.info("Database seeded with {} records", recordsInserted);

            // Step 5: Provision Backup Cosmos DB
            logger.info("Step 5: Provisioning backup Cosmos DB: {}", input.getBackupDbConfig().getServerName());
            CosmosDbResult backupDbResult = cosmosActivities.createCosmosDb(input.getBackupDbConfig());
            resultBuilder.backupDatabase(backupDbResult);
            logger.info("Backup Cosmos DB created successfully: {}", backupDbResult.getServerId());

            // Step 5.1: Configure firewall rules for backup DB
            cosmosActivities.configureFirewallRules(backupDbResult.getServerId(), "0.0.0.0-255.255.255.255");
            logger.info("Firewall rules configured for backup database");

            // Step 5.2: Validate backup DB connection
            boolean backupDbValid = cosmosActivities.validateDatabaseConnection(backupDbResult.getConnectionString());
            if (!backupDbValid) {
                throw new RuntimeException("Backup database connection validation failed");
            }
            logger.info("Backup database connection validated");

            // Step 6: Backup primary database to backup database
            logger.info("Step 6: Backing up primary database to backup database");
            BackupConfig backupConfig = BackupConfig.builder()
                    .sourceConnectionString(primaryDbResult.getConnectionString())
                    .targetConnectionString(backupDbResult.getConnectionString())
                    .databaseName(input.getDatabaseName())
                    .build();

            String backupId = backupActivities.backupDatabase(backupConfig);
            resultBuilder.backupCompleted(true);
            logger.info("Database backup completed: {}", backupId);

            // Step 6.1: Validate backup
            boolean backupValid = backupActivities.validateBackup(
                    primaryDbResult.getConnectionString(),
                    backupDbResult.getConnectionString(),
                    input.getDatabaseName()
            );
            if (!backupValid) {
                throw new RuntimeException("Backup validation failed");
            }
            logger.info("Backup validated successfully");

            // Complete workflow
            Instant endTime = Instant.ofEpochMilli(Workflow.currentTimeMillis());
            resultBuilder.endTime(endTime).status("SUCCESS");

            logger.info("Infrastructure provisioning completed successfully. Duration: {} seconds",
                    Duration.between(startTime, endTime).getSeconds());

            return resultBuilder.build();

        } catch (Exception e) {
            logger.error("Infrastructure provisioning failed", e);
            resultBuilder.status("FAILED").endTime(Instant.ofEpochMilli(Workflow.currentTimeMillis()));
            throw new RuntimeException("Infrastructure provisioning failed: " + e.getMessage(), e);
        }
    }

    /**
     * Returns default schema script for creating tables
     */
    private String getDefaultSchemaScript() {
        return """
                -- Create customers table
                CREATE TABLE IF NOT EXISTS customers (
                    id SERIAL PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    email VARCHAR(255) UNIQUE NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );

                -- Create orders table
                CREATE TABLE IF NOT EXISTS orders (
                    id SERIAL PRIMARY KEY,
                    customer_id INTEGER REFERENCES customers(id),
                    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    total_amount DECIMAL(10, 2) NOT NULL,
                    status VARCHAR(50) DEFAULT 'pending'
                );

                -- Create products table
                CREATE TABLE IF NOT EXISTS products (
                    id SERIAL PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    description TEXT,
                    price DECIMAL(10, 2) NOT NULL,
                    stock_quantity INTEGER DEFAULT 0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );

                -- Create order_items table
                CREATE TABLE IF NOT EXISTS order_items (
                    id SERIAL PRIMARY KEY,
                    order_id INTEGER REFERENCES orders(id),
                    product_id INTEGER REFERENCES products(id),
                    quantity INTEGER NOT NULL,
                    unit_price DECIMAL(10, 2) NOT NULL
                );

                -- Create indexes
                CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON orders(customer_id);
                CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id);
                CREATE INDEX IF NOT EXISTS idx_order_items_product_id ON order_items(product_id);
                """;
    }

    /**
     * Returns default seed data script
     */
    private String getDefaultSeedDataScript() {
        return """
                -- Insert sample customers
                INSERT INTO customers (name, email) VALUES
                    ('John Doe', 'john.doe@example.com'),
                    ('Jane Smith', 'jane.smith@example.com'),
                    ('Bob Johnson', 'bob.johnson@example.com'),
                    ('Alice Williams', 'alice.williams@example.com'),
                    ('Charlie Brown', 'charlie.brown@example.com')
                ON CONFLICT (email) DO NOTHING;

                -- Insert sample products
                INSERT INTO products (name, description, price, stock_quantity) VALUES
                    ('Laptop', 'High-performance laptop', 1299.99, 50),
                    ('Mouse', 'Wireless mouse', 29.99, 200),
                    ('Keyboard', 'Mechanical keyboard', 89.99, 150),
                    ('Monitor', '27-inch 4K monitor', 399.99, 75),
                    ('Headphones', 'Noise-cancelling headphones', 199.99, 100),
                    ('USB Cable', 'USB-C cable', 9.99, 500),
                    ('Webcam', '1080p webcam', 79.99, 120),
                    ('Desk Lamp', 'LED desk lamp', 39.99, 80),
                    ('Office Chair', 'Ergonomic office chair', 299.99, 40),
                    ('Desk Pad', 'Large desk pad', 19.99, 250)
                ON CONFLICT DO NOTHING;

                -- Insert sample orders
                INSERT INTO orders (customer_id, total_amount, status)
                SELECT id, 1329.98, 'completed' FROM customers WHERE email = 'john.doe@example.com'
                UNION ALL
                SELECT id, 489.97, 'pending' FROM customers WHERE email = 'jane.smith@example.com'
                UNION ALL
                SELECT id, 119.98, 'shipped' FROM customers WHERE email = 'bob.johnson@example.com';
                """;
    }
}
