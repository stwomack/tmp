package com.example.temporal.client;

import com.example.temporal.model.InfrastructureProvisioningInput;
import com.example.temporal.model.InfrastructureProvisioningResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Command line runner to start a sample workflow on application startup.
 * Enable with: temporal.workflow.start-on-boot=true
 */
@Component
@ConditionalOnProperty(name = "temporal.workflow.start-on-boot", havingValue = "true")
public class WorkflowStarter implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(WorkflowStarter.class);

    @Autowired
    private InfrastructureProvisioningClient provisioningClient;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public void run(String... args) throws Exception {
        logger.info("=".repeat(80));
        logger.info("Starting sample infrastructure provisioning workflow");
        logger.info("=".repeat(80));

        // Create sample input
        InfrastructureProvisioningInput input =
                provisioningClient.createSampleInput("myproject", "dev");

        logger.info("Workflow Input:");
        logger.info(objectMapper.writeValueAsString(input));

        // Start workflow asynchronously
        String workflowId = provisioningClient.startProvisioning(input);

        logger.info("=".repeat(80));
        logger.info("Workflow started with ID: {}", workflowId);
        logger.info("You can monitor the workflow in the Temporal UI at http://localhost:8233");
        logger.info("=".repeat(80));

        // Optionally, you can wait for the result (commented out for async execution)
        /*
        logger.info("Waiting for workflow to complete...");
        InfrastructureProvisioningResult result = provisioningClient.getWorkflowResult(workflowId);
        logger.info("Workflow Result:");
        logger.info(objectMapper.writeValueAsString(result));
        */
    }
}
