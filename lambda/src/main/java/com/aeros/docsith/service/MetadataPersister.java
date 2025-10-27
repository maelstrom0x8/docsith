package com.aeros.docsith.service;

import com.aeros.docsith.model.DocumentMetadata;
import java.util.List;

public interface MetadataPersister {

    void SaveMetadata(DocumentMetadata metadata);

    DocumentMetadata FindDocument(String documentId);

    DocumentMetadata FindDocumentByS3Key(String s3Key);

    List<DocumentMetadata> FindDocumentsByType(String documentType);

    List<DocumentMetadata> SearchDocuments(String query);

    boolean DeleteDocument(String documentId);
}