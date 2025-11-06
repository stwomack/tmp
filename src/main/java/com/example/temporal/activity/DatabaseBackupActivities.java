package com.example.temporal.activity;

import com.example.temporal.model.BackupConfig;
import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

/**
 * Activities for database backup and restore operations
 */
@ActivityInterface
public interface DatabaseBackupActivities {

    /**
     * Creates a backup of the source database to the target database
     *
     * @param config Backup configuration
     * @return Backup identifier or confirmation message
     */
    @ActivityMethod
    String backupDatabase(BackupConfig config);

    /**
     * Validates that the backup was successful
     *
     * @param sourceConnectionString Source database connection
     * @param targetConnectionString Target database connection
     * @param databaseName Database name
     * @return true if backup is valid (same data count)
     */
    @ActivityMethod
    boolean validateBackup(String sourceConnectionString, String targetConnectionString, String databaseName);
}
