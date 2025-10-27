package com.aeros.docsith.web;

import com.aeros.docsith.service.DocumentProcessor;
import com.amazonaws.services.lambda.runtime.events.S3Event;
import com.amazonaws.services.lambda.runtime.events.models.s3.S3EventNotification;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * Handler for S3 events to trigger document processing.
 */
@ApplicationScoped
public class S3EventHandler {

    private static final Logger LOGGER = Logger.getLogger(S3EventHandler.class);

    private final DocumentProcessor documentProcessor;

    @Inject
    public S3EventHandler(DocumentProcessor documentProcessor) {
        this.documentProcessor = documentProcessor;
        LOGGER.info("S3EventHandler initialized");
    }

    /**
     * Process an S3 event notification.
     * This is the Lambda entry point for S3 events.
     */
    public void handleRequest(S3Event event) {
        LOGGER.info("Received S3 event notification");
        
        if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
            LOGGER.warn("Received empty S3 event notification");
            return;
        }
        
        LOGGER.info("Processing " + event.getRecords().size() + " S3 event records");
        
        for (S3EventNotification.S3EventNotificationRecord record : event.getRecords()) {
            try {
                LOGGER.info(String.format("Processing S3 event: %s", record.getEventName()));
                
                // Only process object creation events
                if (!record.getEventName().startsWith("ObjectCreated")) {
                    LOGGER.info("Skipping non-creation event: " + record.getEventName());
                    continue;
                }
                
                String bucket = record.getS3().getBucket().getName();
                String key = record.getS3().getObject().getKey();
                
                // Skip files in certain directories or with certain extensions if needed
                if (shouldSkipFile(key)) {
                    LOGGER.info(String.format("Skipping file: %s", key));
                    continue;
                }
                
                LOGGER.info(String.format("Processing document from bucket: %s, key: %s", bucket, key));
                documentProcessor.ProcessDocument(bucket, key);
                
            } catch (Exception e) {
                LOGGER.error("Error processing S3 event: " + e.getMessage(), e);
            }
        }
    }
    
    /**
     * Determine if a file should be skipped based on its key.
     */
    private boolean shouldSkipFile(String key) {
        // Skip files in the processed/ or extracted/ directories
        if (key.startsWith("processed/") || key.startsWith("extracted/")) {
            return true;
        }
        
        // Skip files with certain extensions that we don't process
        String lowerKey = key.toLowerCase();
        if (lowerKey.endsWith(".tmp") || lowerKey.endsWith(".temp") || 
            lowerKey.endsWith(".log") || lowerKey.endsWith(".part")) {
            return true;
        }
        
        return false;
    }
}
