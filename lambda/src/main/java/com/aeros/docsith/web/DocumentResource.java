package com.aeros.docsith.web;

import com.aeros.docsith.model.DocumentMetadata;
import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.service.DocumentTypeRegistry;
import com.aeros.docsith.service.MetadataPersister;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Map;

@Path("/v1/documents")
@Produces(MediaType.APPLICATION_JSON)
public class DocumentResource {

    private static final Logger LOGGER = Logger.getLogger(DocumentResource.class);

    private final DocumentTypeRegistry documentTypeRegistry;
    private final MetadataPersister metadataPersister;

    @Inject
    public DocumentResource(
            DocumentTypeRegistry documentTypeRegistry, 
            MetadataPersister metadataPersister) {
        this.documentTypeRegistry = documentTypeRegistry;
        this.metadataPersister = metadataPersister;
        LOGGER.info("DocumentResource initialized");
    }

    @GET
    @Path("/types")
    public Response GetDocumentTypes() {
        try {
            List<DocumentType> documentTypes = documentTypeRegistry.GetAllDocumentTypes();
            return Response.ok(documentTypes).build();
        } catch (Exception e) {
            LOGGER.error("Failed to get document types: " + e.getMessage(), e);
            return Response.status(Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to get document types: " + e.getMessage())
                    .build();
        }
    }

    @GET
    @Path("/{documentId}")
    public Response GetDocument(@PathParam("documentId") String documentId) {
        try {
            DocumentMetadata metadata = metadataPersister.FindDocument(documentId);

            if (metadata == null) {
                LOGGER.warn("Document not found: " + documentId);
                return Response.status(Status.NOT_FOUND)
                        .entity("Document not found: " + documentId)
                        .build();
            }

            return Response.ok(metadata).build();
        } catch (Exception e) {
            LOGGER.error("Failed to get document: " + e.getMessage(), e);
            return Response.status(Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to get document: " + e.getMessage())
                    .build();
        }
    }

    @GET
    @Path("/search")
    public Response SearchDocuments(@QueryParam("q") String query,
            @QueryParam("documentType") String documentType,
            @QueryParam("maxResults") Integer maxResults) {
        try {
            LOGGER.info("Searching documents with query: " + query + ", documentType: " + documentType);
            List<DocumentMetadata> results;
            int limit = maxResults != null && maxResults > 0 ? maxResults : 50;

            if (documentType != null && !documentType.trim().isEmpty()) {
                results = metadataPersister.FindDocumentsByType(documentType);
            } else if (query != null && !query.trim().isEmpty()) {
                results = metadataPersister.SearchDocuments(query);
            } else {
                LOGGER.warn("Search request missing required parameters");
                return Response.status(Status.BAD_REQUEST)
                        .entity("Either 'q' or 'documentType' parameter must be provided")
                        .build();
            }

            // Apply result limit
            if (results.size() > limit) {
                results = results.subList(0, limit);
            }

            LOGGER.info("Found " + results.size() + " documents matching criteria");
            return Response.ok(results).build();
        } catch (Exception e) {
            LOGGER.error("Failed to search documents: " + e.getMessage(), e);
            return Response.status(Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to search documents: " + e.getMessage())
                    .build();
        }
    }
    
    @GET
    @Path("/{documentId}/fields")
    public Response GetDocumentFields(@PathParam("documentId") String documentId) {
        try {
            LOGGER.info("Getting fields for document: " + documentId);
            DocumentMetadata metadata = metadataPersister.FindDocument(documentId);

            if (metadata == null) {
                LOGGER.warn("Document not found: " + documentId);
                return Response.status(Status.NOT_FOUND)
                        .entity("Document not found: " + documentId)
                        .build();
            }
            
            Map<String, Object> fields = metadata.GetExtractedFields();
            
            if (fields == null || fields.isEmpty()) {
                LOGGER.warn("No extracted fields found for document: " + documentId);
                return Response.status(Status.NOT_FOUND)
                        .entity("No extracted fields available for document: " + documentId)
                        .build();
            }

            return Response.ok(fields).build();
        } catch (Exception e) {
            LOGGER.error("Failed to get document fields: " + e.getMessage(), e);
            return Response.status(Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to get document fields: " + e.getMessage())
                    .build();
        }
    }
    
    @GET
    @Path("/{documentId}/summary")
    public Response GetDocumentSummary(@PathParam("documentId") String documentId) {
        try {
            LOGGER.info("Getting summary for document: " + documentId);
            DocumentMetadata metadata = metadataPersister.FindDocument(documentId);

            if (metadata == null) {
                LOGGER.warn("Document not found: " + documentId);
                return Response.status(Status.NOT_FOUND)
                        .entity("Document not found: " + documentId)
                        .build();
            }
            
            String summary = metadata.GetSummary();
            
            if (summary == null || summary.isEmpty()) {
                LOGGER.warn("No summary found for document: " + documentId);
                return Response.status(Status.NOT_FOUND)
                        .entity("No summary available for document: " + documentId)
                        .build();
            }

            return Response.ok(Map.of("summary", summary)).build();
        } catch (Exception e) {
            LOGGER.error("Failed to get document summary: " + e.getMessage(), e);
            return Response.status(Status.INTERNAL_SERVER_ERROR)
                    .entity("Failed to get document summary: " + e.getMessage())
                    .build();
        }
    }
}
