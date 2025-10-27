package com.aeros.docsith.service.impl;

import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.service.DocumentTypeRegistry;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * In-memory implementation of DocumentTypeRegistry.
 */
@ApplicationScoped
public class InMemoryDocumentTypeRegistry implements DocumentTypeRegistry {

    private static final Logger LOGGER = Logger.getLogger(InMemoryDocumentTypeRegistry.class.getName());
    
    private final Map<String, DocumentType> documentTypes = new ConcurrentHashMap<>();
    
    @PostConstruct
    void initialize() {
        // Load predefined document types if needed
        LOGGER.info("Initializing document type registry");
    }
    
    @Override
    public DocumentType GetDocumentType(String typeId) {
        return documentTypes.get(typeId);
    }
    
    @Override
    public void RegisterDocumentType(DocumentType documentType) {
        if (documentType != null && documentType.GetTypeId() != null) {
            documentTypes.put(documentType.GetTypeId(), documentType);
            LOGGER.info("Registered document type: " + documentType.GetTypeId());
        } else {
            LOGGER.warning("Attempted to register null document type or document type with null ID");
        }
    }
    
    @Override
    public List<DocumentType> GetAllDocumentTypes() {
        return Collections.unmodifiableList(new ArrayList<>(documentTypes.values()));
    }
    
    @Override
    public boolean HasDocumentType(String typeId) {
        return documentTypes.containsKey(typeId);
    }
} 