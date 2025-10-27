package com.aeros.docsith.service.impl;

import com.aeros.docsith.model.DocumentMetadata;
import com.aeros.docsith.model.ProcessingStatus;
import com.aeros.docsith.model.Entity;
import com.aeros.docsith.service.MetadataPersister;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementation of MetadataPersister that stores document metadata in
 * DynamoDB.
 */
@ApplicationScoped
public class DynamoDBMetadataPersister implements MetadataPersister {

    private static final Logger LOGGER = Logger.getLogger(DynamoDBMetadataPersister.class);

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;
    private final ObjectMapper objectMapper;

    @Inject
    public DynamoDBMetadataPersister(
            DynamoDbClient dynamoDbClient,
            @ConfigProperty(name = "document.metadata.table-name", defaultValue = "DocumentMetadata") String tableName) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
        this.objectMapper = new ObjectMapper();
        LOGGER.info("Initialized DynamoDBMetadataPersister with table: " + tableName);
    }

    @Override
    public void SaveMetadata(DocumentMetadata metadata) {
        if (metadata == null || metadata.GetDocumentId() == null) {
            LOGGER.warn("Cannot save null metadata or metadata with null ID");
            return;
        }

        try {
            // Set processed date if not already set
            if (metadata.GetProcessedDate() == null) {
                metadata.SetProcessedDate(Instant.now());
            }

            Map<String, AttributeValue> item = convertToItem(metadata);

            PutItemRequest putRequest = PutItemRequest.builder()
                    .tableName(tableName)
                    .item(item)
                    .build();

            dynamoDbClient.putItem(putRequest);
            LOGGER.info("Saved metadata for document: " + metadata.GetDocumentId());
        } catch (Exception e) {
            LOGGER.error("Failed to save document metadata: " + e.getMessage(), e);
            throw new RuntimeException("Failed to save document metadata", e);
        }
    }

    @Override
    public DocumentMetadata FindDocument(String documentId) {
        if (documentId == null) {
            LOGGER.warn("Cannot find document with null ID");
            return null;
        }

        try {
            Map<String, AttributeValue> key = new HashMap<>();
            key.put("documentId", AttributeValue.builder().s(documentId).build());

            GetItemRequest getRequest = GetItemRequest.builder()
                    .tableName(tableName)
                    .key(key)
                    .build();

            GetItemResponse response = dynamoDbClient.getItem(getRequest);

            if (response.hasItem()) {
                DocumentMetadata metadata = convertToMetadata(response.item());
                LOGGER.debug("Found document: " + documentId);
                return metadata;
            } else {
                LOGGER.info("Document not found: " + documentId);
                return null;
            }
        } catch (Exception e) {
            LOGGER.error("Failed to find document: " + e.getMessage(), e);
            return null;
        }
    }

    @Override
    public DocumentMetadata FindDocumentByS3Key(String s3Key) {
        if (s3Key == null) {
            LOGGER.warn("Cannot find document with null S3 key");
            return null;
        }

        try {
            // Use scan operation to find document by S3 key
            // In a production system, you might want to create a GSI (Global Secondary
            // Index) for s3ObjectKey
            Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
            expressionAttributeValues.put(":s3Key", AttributeValue.builder().s(s3Key).build());

            ScanRequest scanRequest = ScanRequest.builder()
                    .tableName(tableName)
                    .filterExpression("s3ObjectKey = :s3Key")
                    .expressionAttributeValues(expressionAttributeValues)
                    .build();

            ScanResponse response = dynamoDbClient.scan(scanRequest);

            if (response.hasItems() && !response.items().isEmpty()) {
                // Return the first matching document
                DocumentMetadata metadata = convertToMetadata(response.items().get(0));
                LOGGER.debug("Found document by S3 key: " + s3Key);
                return metadata;
            } else {
                LOGGER.info("Document not found for S3 key: " + s3Key);
                return null;
            }
        } catch (Exception e) {
            LOGGER.error("Failed to find document by S3 key: " + e.getMessage(), e);
            return null;
        }
    }

    @Override
    public List<DocumentMetadata> FindDocumentsByType(String documentType) {
        if (documentType == null) {
            LOGGER.warn("Cannot find documents with null document type");
            return new ArrayList<>();
        }

        try {
            // Using the documentType as a query parameter (assuming there's a GSI)
            Map<String, String> expressionNames = new HashMap<>();
            expressionNames.put("#dt", "documentType");

            Map<String, AttributeValue> expressionValues = new HashMap<>();
            expressionValues.put(":type", AttributeValue.builder().s(documentType).build());

            QueryRequest queryRequest = QueryRequest.builder()
                    .tableName(tableName)
                    .indexName("DocumentTypeIndex") // This assumes a GSI exists
                    .keyConditionExpression("#dt = :type")
                    .expressionAttributeNames(expressionNames)
                    .expressionAttributeValues(expressionValues)
                    .build();

            QueryResponse response = dynamoDbClient.query(queryRequest);

            List<DocumentMetadata> results = new ArrayList<>();
            for (Map<String, AttributeValue> item : response.items()) {
                results.add(convertToMetadata(item));
            }

            LOGGER.info(String.format("Found %d documents of type: %s", results.size(), documentType));
            return results;
        } catch (Exception e) {
            LOGGER.error("Failed to query documents by type: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<DocumentMetadata> SearchDocuments(String query) {
        if (query == null || query.trim().isEmpty()) {
            LOGGER.warn("Cannot search with null or empty query");
            return new ArrayList<>();
        }

        // For a simple implementation, this does a scan with a filter
        // In production, you'd want to use a more efficient approach
        try {
            String lowercaseQuery = query.toLowerCase();

            ScanRequest scanRequest = ScanRequest.builder()
                    .tableName(tableName)
                    .build();

            ScanResponse response = dynamoDbClient.scan(scanRequest);

            List<DocumentMetadata> results = new ArrayList<>();
            for (Map<String, AttributeValue> item : response.items()) {
                DocumentMetadata metadata = convertToMetadata(item);

                // Check document fields for query matches
                if (matchesQuery(metadata, lowercaseQuery)) {
                    results.add(metadata);
                }
            }

            LOGGER.info(String.format("Found %d documents matching query: %s", results.size(), query));
            return results;
        } catch (Exception e) {
            LOGGER.error("Failed to search documents: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * Check if the document metadata matches the search query.
     */
    private boolean matchesQuery(DocumentMetadata metadata, String query) {
        // Check common text fields
        if (containsIgnoreCase(metadata.GetSummary(), query) ||
                containsIgnoreCase(metadata.GetDocumentType(), query) ||
                containsIgnoreCase(metadata.GetFileName(), query)) {
            return true;
        }

        // Check in extracted field values
        if (metadata.GetExtractedFields() != null) {
            for (Object value : metadata.GetExtractedFields().values()) {
                if (value != null && containsIgnoreCase(value.toString(), query)) {
                    return true;
                }
            }
        }

        // Check in entity texts
        if (metadata.GetEntities() != null) {
            for (Entity entity : metadata.GetEntities()) {
                if (containsIgnoreCase(entity.GetText(), query)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean containsIgnoreCase(String text, String query) {
        return text != null && text.toLowerCase().contains(query);
    }

    @Override
    public boolean DeleteDocument(String documentId) {
        if (documentId == null) {
            LOGGER.warn("Cannot delete document with null ID");
            return false;
        }

        try {
            Map<String, AttributeValue> key = new HashMap<>();
            key.put("documentId", AttributeValue.builder().s(documentId).build());

            DeleteItemRequest deleteRequest = DeleteItemRequest.builder()
                    .tableName(tableName)
                    .key(key)
                    .build();

            dynamoDbClient.deleteItem(deleteRequest);
            LOGGER.info("Deleted document: " + documentId);
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to delete document: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Convert a DocumentMetadata object to a DynamoDB item.
     */
    private Map<String, AttributeValue> convertToItem(DocumentMetadata metadata) {
        Map<String, AttributeValue> item = new HashMap<>();

        // Add all metadata fields to the item
        item.put("documentId", AttributeValue.builder().s(metadata.GetDocumentId()).build());

        putStringIfNotNull(item, "documentType", metadata.GetDocumentType());
        putStringIfNotNull(item, "fileName", metadata.GetFileName());
        putStringIfNotNull(item, "contentType", metadata.GetContentType());
        putStringIfNotNull(item, "s3ObjectKey", metadata.GetS3ObjectKey());
        putStringIfNotNull(item, "summary", metadata.GetSummary());

        if (metadata.GetFileSize() != null) {
            item.put("fileSize", AttributeValue.builder().n(metadata.GetFileSize().toString()).build());
        }

        if (metadata.GetUploadDate() != null) {
            item.put("uploadDate", AttributeValue.builder()
                    .s(metadata.GetUploadDate().toString()).build());
        }

        if (metadata.GetProcessedDate() != null) {
            item.put("processedDate", AttributeValue.builder()
                    .s(metadata.GetProcessedDate().toString()).build());
        }

        if (metadata.GetStatus() != null) {
            item.put("status", AttributeValue.builder().s(metadata.GetStatus().name()).build());
        }

        // Handle entities
        if (metadata.GetEntities() != null && !metadata.GetEntities().isEmpty()) {
            try {
                String entitiesJson = objectMapper.writeValueAsString(metadata.GetEntities());
                item.put("entities", AttributeValue.builder().s(entitiesJson).build());
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to serialize entities: " + e.getMessage());
            }
        }

        // Handle extracted fields
        if (metadata.GetExtractedFields() != null && !metadata.GetExtractedFields().isEmpty()) {
            try {
                String fieldsJson = objectMapper.writeValueAsString(metadata.GetExtractedFields());
                item.put("extractedFields", AttributeValue.builder().s(fieldsJson).build());
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to serialize extracted fields: " + e.getMessage());
            }
        }

        // Handle confidence scores
        if (metadata.GetConfidenceScores() != null && !metadata.GetConfidenceScores().isEmpty()) {
            try {
                String confidenceJson = objectMapper.writeValueAsString(metadata.GetConfidenceScores());
                item.put("confidenceScores", AttributeValue.builder().s(confidenceJson).build());
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to serialize confidence scores: " + e.getMessage());
            }
        }

        return item;
    }

    /**
     * Helper method to add a string attribute if not null.
     */
    private void putStringIfNotNull(Map<String, AttributeValue> item, String key, String value) {
        if (value != null) {
            item.put(key, AttributeValue.builder().s(value).build());
        }
    }

    /**
     * Convert a DynamoDB item to a DocumentMetadata object.
     */
    private DocumentMetadata convertToMetadata(Map<String, AttributeValue> item) {
        DocumentMetadata metadata = new DocumentMetadata();

        metadata.SetDocumentId(getStringValue(item, "documentId"));
        metadata.SetDocumentType(getStringValue(item, "documentType"));
        metadata.SetFileName(getStringValue(item, "fileName"));
        metadata.SetContentType(getStringValue(item, "contentType"));
        metadata.SetS3ObjectKey(getStringValue(item, "s3ObjectKey"));
        metadata.SetSummary(getStringValue(item, "summary"));

        if (item.containsKey("fileSize")) {
            try {
                metadata.SetFileSize(Long.parseLong(item.get("fileSize").n()));
            } catch (NumberFormatException e) {
                LOGGER.warn("Invalid fileSize in database: " + item.get("fileSize").n());
            }
        }

        if (item.containsKey("uploadDate")) {
            try {
                metadata.SetUploadDate(Instant.parse(item.get("uploadDate").s()));
            } catch (Exception e) {
                LOGGER.warn("Invalid uploadDate in database: " + item.get("uploadDate").s());
            }
        }

        if (item.containsKey("processedDate")) {
            try {
                metadata.SetProcessedDate(Instant.parse(item.get("processedDate").s()));
            } catch (Exception e) {
                LOGGER.warn("Invalid processedDate in database: " + item.get("processedDate").s());
            }
        }

        if (item.containsKey("status")) {
            try {
                metadata.SetStatus(ProcessingStatus.valueOf(item.get("status").s()));
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Invalid status in database: " + item.get("status").s());
            }
        }

        // Handle entities
        if (item.containsKey("entities")) {
            try {
                List<Entity> entities = objectMapper.readValue(
                        item.get("entities").s(),
                        new TypeReference<List<Entity>>() {
                        });
                metadata.SetEntities(entities);
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to deserialize entities: " + e.getMessage());
            }
        }

        // Handle extracted fields
        if (item.containsKey("extractedFields")) {
            try {
                Map<String, Object> fields = objectMapper.readValue(
                        item.get("extractedFields").s(),
                        new TypeReference<Map<String, Object>>() {
                        });
                metadata.SetExtractedFields(fields);
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to deserialize extracted fields: " + e.getMessage());
            }
        }

        // Handle confidence scores
        if (item.containsKey("confidenceScores")) {
            try {
                Map<String, Double> confidence = objectMapper.readValue(
                        item.get("confidenceScores").s(),
                        new TypeReference<Map<String, Double>>() {
                        });
                metadata.SetConfidenceScores(confidence);
            } catch (JsonProcessingException e) {
                LOGGER.warn("Failed to deserialize confidence scores: " + e.getMessage());
            }
        }

        return metadata;
    }

    /**
     * Helper method to get a string value from a DynamoDB item.
     */
    private String getStringValue(Map<String, AttributeValue> item, String key) {
        return Optional.ofNullable(item.get(key))
                .map(AttributeValue::s)
                .orElse(null);
    }
}
