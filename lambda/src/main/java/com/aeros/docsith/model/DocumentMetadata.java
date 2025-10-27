package com.aeros.docsith.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents metadata for a processed document.
 * This includes document identifiers, extracted content, and AI analysis
 * results.
 */
public class DocumentMetadata {

    private String documentId;
    private String documentType;
    private String fileName;
    private Long fileSize;
    private Instant uploadDate;
    private Instant processedDate;
    private String summary;
    private String s3ObjectKey;
    private String contentType;
    private ProcessingStatus status;
    private String processingError; // Add field for tracking processing errors
    private List<Entity> entities;
    private Map<String, Object> extractedFields;
    private Map<String, Double> confidenceScores;

    public DocumentMetadata() {
        this.entities = new ArrayList<>();
        this.extractedFields = new HashMap<>();
        this.confidenceScores = new HashMap<>();
        this.uploadDate = Instant.now();
    }

    public String GetDocumentId() {
        return documentId;
    }

    public void SetDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String GetDocumentType() {
        return documentType;
    }

    public void SetDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String GetFileName() {
        return fileName;
    }

    public void SetFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long GetFileSize() {
        return fileSize;
    }

    public void SetFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Instant GetUploadDate() {
        return uploadDate;
    }

    public void SetUploadDate(Instant uploadDate) {
        this.uploadDate = uploadDate;
    }

    public Instant GetProcessedDate() {
        return processedDate;
    }

    public void SetProcessedDate(Instant processedDate) {
        this.processedDate = processedDate;
    }

    public String GetSummary() {
        return summary;
    }

    public void SetSummary(String summary) {
        this.summary = summary;
    }

    public String GetS3ObjectKey() {
        return s3ObjectKey;
    }

    public void SetS3ObjectKey(String s3ObjectKey) {
        this.s3ObjectKey = s3ObjectKey;
    }

    public String GetContentType() {
        return contentType;
    }

    public void SetContentType(String contentType) {
        this.contentType = contentType;
    }

    public ProcessingStatus GetStatus() {
        return status;
    }

    public void SetStatus(ProcessingStatus status) {
        this.status = status;
    }

    public String GetProcessingError() {
        return processingError;
    }

    public void SetProcessingError(String processingError) {
        this.processingError = processingError;
    }

    public List<Entity> GetEntities() {
        return entities;
    }

    public void SetEntities(List<Entity> entities) {
        this.entities = entities;
    }

    public void AddEntity(Entity entity) {
        if (this.entities == null) {
            this.entities = new ArrayList<>();
        }
        this.entities.add(entity);
    }

    public Map<String, Object> GetExtractedFields() {
        return extractedFields;
    }

    public void SetExtractedFields(Map<String, Object> extractedFields) {
        this.extractedFields = extractedFields;
    }

    public void AddExtractedField(String fieldName, Object value, Double confidence) {
        if (this.extractedFields == null) {
            this.extractedFields = new HashMap<>();
            this.confidenceScores = new HashMap<>();
        }

        this.extractedFields.put(fieldName, value);
        this.confidenceScores.put(fieldName, confidence);
    }

    public Map<String, Double> GetConfidenceScores() {
        return confidenceScores;
    }

    public void SetConfidenceScores(Map<String, Double> confidenceScores) {
        this.confidenceScores = confidenceScores;
    }
}