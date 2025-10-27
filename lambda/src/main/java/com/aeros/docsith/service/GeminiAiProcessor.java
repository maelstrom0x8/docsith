package com.aeros.docsith.service;

import com.aeros.docsith.model.Entity;
import java.util.AbstractMap.SimpleEntry;
import java.util.List;
import java.util.Map;

/**
 * Interface for AI operations performed via LangChain4j with Google Gemini.
 */
public interface GeminiAiProcessor {

    /**
     * Generate a concise summary of document content.
     * 
     * @param text The document text content
     * @return A summary of the document
     */
    String GenerateSummary(String text);

    /**
     * Extract entities from document content.
     * 
     * @param text The document text content
     * @return List of extracted entities
     */
    List<Entity> ExtractEntities(String text);

    /**
     * Extract fields based on document type without a formal schema.
     * 
     * @param text         The document text content
     * @param documentType The document type identifier
     * @return A pair containing extracted fields and confidence scores
     */
    SimpleEntry<Map<String, Object>, Map<String, Double>> ExtractTypeSpecificFields(String text, String documentType);

    /**
     * Generate a type-specific prompt for Google Gemini.
     * 
     * @param text         The document text content
     * @param documentType The document type identifier
     * @return The generated prompt
     */
    String GenerateTypeSpecificPrompt(String text, String documentType);
}
