package com.example.temporal.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Configuration for database backup and restore
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackupConfig implements Serializable {
    private String sourceConnectionString;
    private String targetConnectionString;
    private String databaseName;
}
