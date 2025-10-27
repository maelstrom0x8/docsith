package com.aeros.docsith.model;

/**
 * Enum representing the processing status of a document.
 * Used to track the lifecycle of a document as it goes through the processing pipeline.
 */
public enum ProcessingStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    PARTIAL_SUCCESS
} 