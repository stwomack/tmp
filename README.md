# Temporal Azure Infrastructure Provisioning

A comprehensive demonstration of Temporal workflows using the Java SDK with Spring Boot to orchestrate multi-step Azure infrastructure provisioning.

## Overview

This project demonstrates a complex, multi-step infrastructure provisioning workflow that:

1. **Provisions an AKS (Azure Kubernetes Service) cluster**
2. **Creates a primary Cosmos DB for PostgreSQL instance** with schema and sample data
3. **Creates a backup Cosmos DB for PostgreSQL instance** as a replica of the primary

The workflow showcases Temporal's key features:
- **Reliability**: Automatic retries with exponential backoff
- **Observability**: Full workflow execution history in Temporal UI
- **Durability**: Workflow state persisted across failures
- **Scalability**: Activities can run in parallel across multiple workers
- **Spring Integration**: Full Spring Boot autoconfiguration and dependency injection

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    Temporal Workflow Engine                      │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│            InfrastructureProvisioningWorkflow                    │
│  (Orchestrates the complete provisioning process)               │
└─────────────────────────────────────────────────────────────────┘
         │              │                │              │
         ▼              ▼                ▼              ▼
    ┌────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐
    │  AKS   │   │ Cosmos   │   │ Database │   │ Backup   │
    │Activity│   │   DB     │   │  Schema  │   │Activity  │
    │        │   │ Activity │   │ Activity │   │          │
    └────────┘   └──────────┘   └──────────┘   └──────────┘
         │              │                │              │
         ▼              ▼                ▼              ▼
    ┌────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐
    │  AKS   │   │ Primary  │   │  Schema  │   │ Backup   │
    │Cluster │   │Cosmos DB │   │   +      │   │Cosmos DB │
    │        │   │          │   │   Data   │   │          │
    └────────┘   └──────────┘   └──────────┘   └──────────┘
```

## Project Structure

```
src/main/java/com/example/temporal/
├── TemporalAzureInfrastructureApplication.java  # Main Spring Boot app
├── activity/                                     # Activity implementations
│   ├── AksProvisioningActivities.java
│   ├── AksProvisioningActivitiesImpl.java
│   ├── CosmosDbProvisioningActivities.java
│   ├── CosmosDbProvisioningActivitiesImpl.java
│   ├── DatabaseSchemaActivities.java
│   ├── DatabaseSchemaActivitiesImpl.java
│   ├── DatabaseBackupActivities.java
│   └── DatabaseBackupActivitiesImpl.java
├── workflow/                                     # Workflow definitions
│   ├── InfrastructureProvisioningWorkflow.java
│   └── InfrastructureProvisioningWorkflowImpl.java
├── model/                                        # Data models
│   ├── AksClusterConfig.java
│   ├── AksClusterResult.java
│   ├── CosmosDbConfig.java
│   ├── CosmosDbResult.java
│   ├── DatabaseSchemaConfig.java
│   ├── BackupConfig.java
│   ├── InfrastructureProvisioningInput.java
│   └── InfrastructureProvisioningResult.java
├── config/                                       # Spring/Temporal config
│   ├── TemporalConfig.java
│   └── TemporalWorkerAutoStart.java
└── client/                                       # Client and REST API
    ├── InfrastructureProvisioningClient.java
    ├── InfrastructureProvisioningController.java
    └── WorkflowStarter.java
```

## Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **Docker** and **Docker Compose** (for running Temporal locally)
- **Azure CLI** (optional, for real Azure provisioning)

## Quick Start

### 1. Start Temporal Server

The easiest way to run Temporal locally is using Docker Compose:

```bash
# Download Temporal's docker-compose file
curl -L https://github.com/temporalio/docker-compose/archive/main.zip -o temporal.zip
unzip temporal.zip
cd docker-compose-main

# Start Temporal
docker-compose up -d
```

Or use the Temporal CLI:

```bash
temporal server start-dev
```

The Temporal UI will be available at: **http://localhost:8233**

### 2. Build the Application

```bash
mvn clean package
```

### 3. Run the Application

```bash
# Run with default profile (worker mode)
mvn spring-boot:run

# Or run with dev profile (auto-starts a demo workflow)
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The application will:
- Start the Temporal worker that listens for workflow tasks
- (In dev mode) Automatically trigger a sample workflow
- Expose REST API on port 8080

## Usage

### Option 1: REST API

Start a sample provisioning workflow:

```bash
curl -X POST "http://localhost:8080/api/infrastructure/provision/sample?project=myapp&env=dev"
```

Response:
```json
{
  "workflowId": "infrastructure-myapp-abc123",
  "project": "myapp",
  "environment": "dev",
  "status": "STARTED",
  "message": "Sample infrastructure provisioning workflow started",
  "temporalUI": "http://localhost:8233"
}
```

Start a workflow with custom configuration:

```bash
curl -X POST http://localhost:8080/api/infrastructure/provision \
  -H "Content-Type: application/json" \
  -d '{
    "projectName": "myapp",
    "environment": "prod",
    "databaseName": "appdb",
    "aksConfig": {
      "clusterName": "myapp-aks-prod",
      "resourceGroupName": "myapp-rg-prod",
      "region": "eastus",
      "dnsPrefix": "myapp-prod",
      "nodeCount": 5,
      "vmSize": "Standard_DS3_v2",
      "kubernetesVersion": "1.27.0"
    },
    "primaryDbConfig": {
      "serverName": "myapp-db-primary",
      "resourceGroupName": "myapp-rg-prod",
      "region": "eastus",
      "administratorLogin": "dbadmin",
      "administratorPassword": "SecureP@ssw0rd!",
      "coordinatorVCores": "8",
      "coordinatorStorageQuotaInMb": "262144",
      "enableHa": true,
      "postgresqlVersion": "15"
    },
    "backupDbConfig": {
      "serverName": "myapp-db-backup",
      "resourceGroupName": "myapp-rg-prod",
      "region": "westus",
      "administratorLogin": "dbadmin",
      "administratorPassword": "SecureP@ssw0rd!",
      "coordinatorVCores": "4",
      "coordinatorStorageQuotaInMb": "131072",
      "enableHa": false,
      "postgresqlVersion": "15"
    }
  }'
```

### Option 2: Programmatic Client

```java
@Autowired
private InfrastructureProvisioningClient client;

public void provisionInfrastructure() {
    InfrastructureProvisioningInput input =
        client.createSampleInput("myproject", "dev");

    // Start async
    String workflowId = client.startProvisioning(input);

    // Or start and wait for result
    InfrastructureProvisioningResult result =
        client.startAndWaitForProvisioning(input);
}
```

### Option 3: Auto-start on Boot

Enable in `application.yml`:

```yaml
temporal:
  workflow:
    start-on-boot: true
```

Or run with dev profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Monitoring

### Temporal UI

Open **http://localhost:8233** to view:
- Running and completed workflows
- Workflow execution history
- Activity retry attempts
- Event timeline
- Stack traces for failures

### Application Logs

The application provides detailed logging:

```
2024-01-15 10:30:00 - Starting infrastructure provisioning for project: myproject environment: dev
2024-01-15 10:30:01 - Step 1: Provisioning AKS cluster: myproject-aks-dev
2024-01-15 10:30:15 - AKS cluster created successfully: /subscriptions/.../myproject-aks-dev
2024-01-15 10:30:16 - Step 2: Provisioning primary Cosmos DB: myproject-cosmosdb-primary-dev
...
```

## Configuration

### Temporal Connection

Configure in `application.yml`:

```yaml
temporal:
  service:
    host: localhost    # Temporal server host
    port: 7233        # Temporal server port
  namespace: default  # Temporal namespace
  task-queue: infrastructure-provisioning
  worker:
    auto-start: true  # Auto-start worker on boot
```

### Workflow Behavior

```yaml
temporal:
  workflow:
    start-on-boot: false  # Set to true to auto-start demo workflow
```

## Workflow Features

### Automatic Retries

Activities are configured with exponential backoff:

```java
RetryOptions.newBuilder()
    .setInitialInterval(Duration.ofSeconds(1))
    .setMaximumInterval(Duration.ofMinutes(1))
    .setBackoffCoefficient(2.0)
    .setMaximumAttempts(5)
    .build()
```

### Heartbeats

Long-running activities send heartbeats to detect worker failures:

```java
Activity.getExecutionContext().heartbeat("Provisioning AKS cluster... 50% complete");
```

### Validation Steps

Each provisioning step includes validation:
- AKS cluster health check
- Database connection validation
- Schema verification
- Backup integrity check

### Workflow History

Every step is recorded in Temporal's event history, providing:
- Complete audit trail
- Ability to replay workflows
- Debugging capabilities
- Compliance records

## Database Schema

The workflow creates a sample e-commerce schema:

- **customers** - Customer information
- **products** - Product catalog
- **orders** - Customer orders
- **order_items** - Order line items

With sample data for testing.

## Production Considerations

### Azure Authentication

For real Azure provisioning, configure Azure credentials:

```java
TokenCredential credential = new DefaultAzureCredentialBuilder().build();
```

Supported authentication methods:
- Managed Identity (recommended for Azure VMs)
- Service Principal
- Azure CLI
- Environment variables

### Security

- **Never commit passwords** to version control
- Use **Azure Key Vault** for secrets
- Configure **minimal RBAC permissions**
- Enable **network security groups**
- Use **private endpoints** for databases

### High Availability

- Run multiple worker instances
- Use Temporal Cloud or self-hosted cluster
- Configure database backups
- Implement disaster recovery

### Monitoring

- Integrate with Azure Monitor
- Set up alerts for workflow failures
- Track provisioning metrics
- Monitor resource costs

## Testing

Run tests:

```bash
mvn test
```

The project includes:
- Unit tests for activities
- Workflow unit tests using Temporal's test framework
- Integration tests

## Troubleshooting

### Temporal server not running

```
Error: Failed to connect to Temporal server at localhost:7233
```

**Solution**: Start Temporal server with Docker Compose or Temporal CLI

### Worker not starting

```
Error: Worker factory not started
```

**Solution**: Ensure `temporal.worker.auto-start=true` in configuration

### Workflow not appearing in UI

**Solution**:
1. Check worker is running and connected
2. Verify task queue name matches
3. Check namespace configuration

## Current Implementation Status

**Note**: This is a **demonstration project** with simulated Azure provisioning. The activity implementations include:

✅ Complete workflow orchestration
✅ Activity interfaces and Spring configuration
✅ Retry logic and error handling
✅ Heartbeats and timeouts
⚠️ **Simulated Azure SDK calls** (replace with real Azure SDK for production)

To use real Azure provisioning, uncomment the Azure SDK code in the activity implementations and configure Azure credentials.

## Additional Resources

- [Temporal Documentation](https://docs.temporal.io/)
- [Temporal Java SDK](https://github.com/temporalio/sdk-java)
- [Spring Boot Temporal Starter](https://github.com/temporalio/sdk-java/tree/master/temporal-spring-boot-starter-alpha)
- [Azure SDK for Java](https://github.com/Azure/azure-sdk-for-java)
- [Azure Kubernetes Service](https://azure.microsoft.com/en-us/products/kubernetes-service)
- [Azure Cosmos DB for PostgreSQL](https://learn.microsoft.com/en-us/azure/cosmos-db/postgresql/)

## License

MIT License - See LICENSE file for details

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.
