package com.example.temporal.client;

import com.example.temporal.model.InfrastructureProvisioningInput;
import com.example.temporal.model.InfrastructureProvisioningResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for triggering infrastructure provisioning workflows
 */
@RestController
@RequestMapping("/api/infrastructure")
public class InfrastructureProvisioningController {

    private static final Logger logger = LoggerFactory.getLogger(InfrastructureProvisioningController.class);

    @Autowired
    private InfrastructureProvisioningClient provisioningClient;

    /**
     * Start a new infrastructure provisioning workflow
     *
     * POST /api/infrastructure/provision
     */
    @PostMapping("/provision")
    public ResponseEntity<Map<String, String>> startProvisioning(
            @RequestBody InfrastructureProvisioningInput input) {

        logger.info("Received provisioning request for project: {}", input.getProjectName());

        String workflowId = provisioningClient.startProvisioning(input);

        Map<String, String> response = new HashMap<>();
        response.put("workflowId", workflowId);
        response.put("status", "STARTED");
        response.put("message", "Infrastructure provisioning workflow started successfully");

        return ResponseEntity.ok(response);
    }

    /**
     * Start a workflow with sample data
     *
     * POST /api/infrastructure/provision/sample?project=myproject&env=dev
     */
    @PostMapping("/provision/sample")
    public ResponseEntity<Map<String, String>> startSampleProvisioning(
            @RequestParam(defaultValue = "myproject") String project,
            @RequestParam(defaultValue = "dev") String env) {

        logger.info("Received sample provisioning request for project: {}, env: {}", project, env);

        InfrastructureProvisioningInput input = provisioningClient.createSampleInput(project, env);
        String workflowId = provisioningClient.startProvisioning(input);

        Map<String, String> response = new HashMap<>();
        response.put("workflowId", workflowId);
        response.put("project", project);
        response.put("environment", env);
        response.put("status", "STARTED");
        response.put("message", "Sample infrastructure provisioning workflow started");
        response.put("temporalUI", "http://localhost:8233");

        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint
     *
     * GET /api/infrastructure/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "Infrastructure Provisioning API");
        return ResponseEntity.ok(response);
    }
}
