package com.aeros.docsith.service;

import com.aeros.docsith.model.DocumentType;
import java.util.AbstractMap.SimpleEntry;
import java.util.Map;

/**
 * Interface for extracting structured fields from document text based on document type schemas.
 */
public interface FieldExtractor {
    
    /**
     * Extract fields from document text based on document type schema.
     * 
     * @param text The document text content
     * @param documentType The document type schema defining expected fields
     * @return A pair containing extracted fields and their confidence scores
     */
    SimpleEntry<Map<String, Object>, Map<String, Double>> ExtractFields(String text, DocumentType documentType);
    
    /**
     * Normalize field names based on aliases defined in the document type.
     * 
     * @param fieldName The detected field name
     * @param documentType The document type with field alias definitions
     * @return The canonical field name if an alias is found, or the original field name
     */
    String NormalizeFieldName(String fieldName, DocumentType documentType);
} 