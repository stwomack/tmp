package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Configuration for database schema and data seeding
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseSchemaConfig implements Serializable {
    private String databaseName;
    private String connectionString;
    private String schemaScript;
    private String seedDataScript;
}
