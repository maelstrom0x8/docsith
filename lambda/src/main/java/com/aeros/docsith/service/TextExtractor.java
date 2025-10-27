package com.aeros.docsith.service;

/**
 * Interface for extracting text content from documents stored in S3.
 */
public interface TextExtractor {
    
    /**
     * Extract text from a document in S3.
     * 
     * @param bucket The S3 bucket containing the document
     * @param key The S3 key (path) to the document
     * @return The extracted text content
     */
    String ExtractText(String bucket, String key);
} 