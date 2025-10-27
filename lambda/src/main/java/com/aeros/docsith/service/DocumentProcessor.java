package com.aeros.docsith.service;

import com.aeros.docsith.model.DocumentMetadata;
import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.model.Entity;
import com.aeros.docsith.model.ProcessingStatus;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.util.AbstractMap.SimpleEntry;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;

/**
 * Main service for coordinating document processing workflow.
 */
@ApplicationScoped
public class DocumentProcessor {

    private static final Logger LOGGER = Logger.getLogger(DocumentProcessor.class);

    private final S3Client s3Client;
    private final TextExtractor textExtractor;
    private final GeminiAiProcessor aiProcessor;
    private final DocumentTypeRegistry documentTypeRegistry;
    private final FieldExtractor fieldExtractor;
    private final MetadataPersister metadataPersister;

    @RestClient
    private OCRSpaceService ocrSpaceService;

    @Inject
    public DocumentProcessor(
            S3Client s3Client,
            TextExtractor textExtractor,
            GeminiAiProcessor aiProcessor,
            DocumentTypeRegistry documentTypeRegistry,
            FieldExtractor fieldExtractor,
            MetadataPersister metadataPersister) {
        this.s3Client = s3Client;
        this.textExtractor = textExtractor;
        this.aiProcessor = aiProcessor;
        this.documentTypeRegistry = documentTypeRegistry;
        this.fieldExtractor = fieldExtractor;
        this.metadataPersister = metadataPersister;
        LOGGER.info("DocumentProcessor initialized");
    }

    /**
     * Process a document stored in S3.
     * 
     * @param bucket The S3 bucket containing the document
     * @param key    The S3 key (path) to the document
     */
    public void ProcessDocument(String bucket, String key) {
        LOGGER.info(String.format("Processing document from bucket: %s, key: %s", bucket, key));

        try {
            // Get object metadata from S3
            HeadObjectResponse objectMetadata = getS3ObjectMetadata(bucket, key);

            // Check if we've already processed this document
            DocumentMetadata existingMetadata = findExistingMetadata(key);
            if (existingMetadata != null && ProcessingStatus.COMPLETED.equals(existingMetadata.GetStatus())) {
                LOGGER.info(String.format("Document already processed: %s", key));
                return;
            }

            // Create or update metadata record
            DocumentMetadata metadata = existingMetadata != null ? existingMetadata
                    : createNewMetadata(key, objectMetadata);
            metadata.SetStatus(ProcessingStatus.PROCESSING);
            metadataPersister.SaveMetadata(metadata);

            // Extract text content from the document
            LOGGER.debug("Extracting text from document: " + key);
            String text = textExtractor.ExtractText(bucket, key);
            if (text == null || text.isEmpty()) {
                metadata.SetStatus(ProcessingStatus.FAILED);
                metadataPersister.SaveMetadata(metadata);
                LOGGER.warn(String.format("Failed to extract text from document: %s", key));
                return;
            }

            // Process the document text
            processDocumentText(bucket, key, metadata, text);

        } catch (Exception e) {
            LOGGER.error("Error processing document: " + e.getMessage(), e);
            updateMetadataWithFailure(key, e);
        }
    }

    /**
     * Process the extracted text content of a document.
     */
    private void processDocumentText(String bucket, String key, DocumentMetadata metadata, String text) {
        try {
            // Generate a summary
            LOGGER.debug("Generating summary for document: " + key);
            String summary = aiProcessor.GenerateSummary(text);
            metadata.SetSummary(summary);

            // Detect document type if not already set
            if (metadata.GetDocumentType() == null || metadata.GetDocumentType().isEmpty()) {
                // For now, default to "document" type
                metadata.SetDocumentType("document");
                LOGGER.debug("Using default document type: document");
            }

            // Get document type schema if available
            DocumentType documentType = null;
            if (metadata.GetDocumentType() != null) {
                documentType = documentTypeRegistry.GetDocumentType(metadata.GetDocumentType());
                if (documentType != null) {
                    LOGGER.debug("Found document type schema: " + documentType.GetTypeName());
                }
            }

            // Extract fields based on document type
            LOGGER.debug("Extracting fields for document: " + key);
            if (documentType != null) {
                // Use schema-based extraction
                SimpleEntry<Map<String, Object>, Map<String, Double>> extractionResult = fieldExtractor
                        .ExtractFields(text, documentType);
                metadata.SetExtractedFields(extractionResult.getKey());
                metadata.SetConfidenceScores(extractionResult.getValue());
                LOGGER.debug(String.format("Extracted %d fields using schema-based extraction",
                        extractionResult.getKey().size()));
            } else {
                // Use AI-based extraction
                SimpleEntry<Map<String, Object>, Map<String, Double>> extractionResult = aiProcessor
                        .ExtractTypeSpecificFields(text, metadata.GetDocumentType());
                metadata.SetExtractedFields(extractionResult.getKey());
                metadata.SetConfidenceScores(extractionResult.getValue());
                LOGGER.debug(String.format("Extracted %d fields using AI-based extraction",
                        extractionResult.getKey().size()));
            }

            // Extract entities
            LOGGER.debug("Extracting entities for document: " + key);
            List<Entity> entities = aiProcessor.ExtractEntities(text);
            metadata.SetEntities(entities);
            LOGGER.debug(String.format("Extracted %d entities", entities.size()));

            // Mark as complete
            metadata.SetStatus(ProcessingStatus.COMPLETED);
            metadata.SetProcessedDate(Instant.now());
            metadataPersister.SaveMetadata(metadata);

            LOGGER.info(String.format("Successfully processed document: %s", key));
        } catch (Exception e) {
            LOGGER.error("Error processing document text: " + e.getMessage(), e);
            metadata.SetStatus(ProcessingStatus.FAILED);
            metadataPersister.SaveMetadata(metadata);
        }
    }

    /**
     * Get S3 object metadata.
     */
    private HeadObjectResponse getS3ObjectMetadata(String bucket, String key) {
        try {
            HeadObjectRequest headRequest = HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();

            return s3Client.headObject(headRequest);
        } catch (Exception e) {
            LOGGER.error("Error getting S3 object metadata: " + e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Find existing metadata for a document by its S3 key.
     */
    private DocumentMetadata findExistingMetadata(String key) {
        try {
            // This is a simplistic implementation
            // In a real system, you'd want to query DynamoDB by S3 key
            List<DocumentMetadata> allDocuments = metadataPersister.SearchDocuments(key);
            for (DocumentMetadata doc : allDocuments) {
                if (key.equals(doc.GetS3ObjectKey())) {
                    return doc;
                }
            }
            return null;
        } catch (Exception e) {
            LOGGER.warn("Error finding existing metadata: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Create new metadata for a document.
     */
    private DocumentMetadata createNewMetadata(String key, HeadObjectResponse objectMetadata) {
        DocumentMetadata metadata = new DocumentMetadata();
        metadata.SetDocumentId(UUID.randomUUID().toString());
        metadata.SetS3ObjectKey(key);

        // Extract filename from the key
        String fileName = key.substring(key.lastIndexOf('/') + 1);
        metadata.SetFileName(fileName);

        // Set content type and size from S3 metadata
        metadata.SetContentType(objectMetadata.contentType());
        metadata.SetFileSize(objectMetadata.contentLength());

        // Set upload time
        metadata.SetUploadDate(Instant.now());

        return metadata;
    }

    /**
     * Update metadata with failure status.
     */
    private void updateMetadataWithFailure(String key, Exception e) {
        try {
            DocumentMetadata metadata = findExistingMetadata(key);

            if (metadata == null) {
                metadata = new DocumentMetadata();
                metadata.SetDocumentId(UUID.randomUUID().toString());
                metadata.SetS3ObjectKey(key);

                // Extract filename from the key
                String fileName = key.substring(key.lastIndexOf('/') + 1);
                metadata.SetFileName(fileName);
            }

            metadata.SetStatus(ProcessingStatus.FAILED);
            metadataPersister.SaveMetadata(metadata);
        } catch (Exception ex) {
            LOGGER.error("Failed to update metadata with failure status: " + ex.getMessage(), ex);
        }
    }
}
