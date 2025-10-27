package com.aeros.docsith.service;

import com.aeros.docsith.model.DocumentType;
import java.util.List;

/**
 * Interface for managing document type schemas and definitions.
 */
public interface DocumentTypeRegistry {
    
    /**
     * Get a document type schema by its type identifier.
     * 
     * @param typeId The document type identifier
     * @return The document type schema or null if not found
     */
    DocumentType GetDocumentType(String typeId);
    
    /**
     * Register a new document type schema.
     * 
     * @param documentType The document type schema to register
     */
    void RegisterDocumentType(DocumentType documentType);
    
    /**
     * Get all registered document types.
     * 
     * @return A list of all registered document types
     */
    List<DocumentType> GetAllDocumentTypes();
    
    /**
     * Check if a document type is registered.
     * 
     * @param typeId The document type identifier
     * @return True if the document type is registered, false otherwise
     */
    boolean HasDocumentType(String typeId);
} 