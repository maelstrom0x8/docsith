package com.aeros.docsith.web;

import com.aeros.docsith.service.MetadataPersister;
import com.aeros.docsith.model.ProcessingStatus;
import com.aeros.docsith.model.DocumentMetadata;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Path("/v1")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UploadResource {

    private static final Logger LOGGER = Logger.getLogger(UploadResource.class);
    private static final String BUCKET_NAME = System.getenv("S3_BUCKET_NAME");
    private static final Duration PRESIGNED_URL_DURATION = Duration.ofMinutes(15);

    private final S3Presigner s3Presigner;
    private final MetadataPersister metadataPersister;

    @Inject
    public UploadResource(S3Presigner s3Presigner, MetadataPersister metadataPersister) {
        this.s3Presigner = s3Presigner;
        this.metadataPersister = metadataPersister;
        LOGGER.info("UploadResource initialized with bucket: " + BUCKET_NAME);
    }

    @POST
    @Path("/get-presigned-url")
    public Response getPresignedUrl(PresignedUrlRequest request) {
        try {
            LOGGER.info("Generating presigned URL for file: " + request.fileName);

            // Validate input
            if (request.fileName == null || request.fileName.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "File name is required"))
                        .build();
            }

            if (request.s3Key == null || request.s3Key.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "S3 key is required"))
                        .build();
            }

            if (BUCKET_NAME == null || BUCKET_NAME.trim().isEmpty()) {
                LOGGER.error("S3_BUCKET_NAME environment variable not set");
                return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                        .entity(Map.of("error", "Server configuration error"))
                        .build();
            }

            // Create the S3 put object request
            PutObjectRequest objectRequest = PutObjectRequest.builder()
                    .bucket(BUCKET_NAME)
                    .key(request.s3Key)
                    .contentType(request.fileType)
                    .contentLength(request.fileSize)
                    .metadata(Map.of(
                            "original-filename", request.fileName,
                            "document-type", request.documentType,
                            "upload-timestamp", String.valueOf(System.currentTimeMillis())))
                    .build();

            // Create the presigned request
            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(PRESIGNED_URL_DURATION)
                    .putObjectRequest(objectRequest)
                    .build();

            // Generate the presigned URL
            PresignedPutObjectRequest presignedRequest = s3Presigner.presignPutObject(presignRequest);
            String presignedUrl = presignedRequest.url().toString();

            LOGGER.info("Generated presigned URL for S3 key: " + request.s3Key);

            // Create response
            Map<String, Object> response = new HashMap<>();
            response.put("uploadUrl", presignedUrl);
            response.put("s3Key", request.s3Key);
            response.put("expiresIn", PRESIGNED_URL_DURATION.toMinutes()); // Store initial metadata for tracking
            try {
                DocumentMetadata metadata = new DocumentMetadata();
                metadata.SetS3ObjectKey(request.s3Key);
                metadata.SetFileName(request.fileName);
                metadata.SetFileSize(request.fileSize);
                metadata.SetContentType(request.fileType);
                metadata.SetDocumentType(request.documentType);
                metadata.SetStatus(ProcessingStatus.PENDING);

                metadataPersister.SaveMetadata(metadata);
                LOGGER.info("Saved initial metadata for S3 key: " + request.s3Key);
            } catch (Exception e) {
                LOGGER.warn("Failed to save initial metadata: " + e.getMessage(), e);
                // Don't fail the request if metadata save fails
            }

            return Response.ok(response).build();

        } catch (Exception e) {
            LOGGER.error("Failed to generate presigned URL: " + e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to generate upload URL: " + e.getMessage()))
                    .build();
        }
    }

    @GET
    @Path("/document-status/{s3Key}")
    public Response getDocumentStatus(@PathParam("s3Key") String s3Key) {
        try {
            LOGGER.info("Getting document status for S3 key: " + s3Key);

            if (s3Key == null || s3Key.trim().isEmpty()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "S3 key is required"))
                        .build();
            } // Get document metadata
            DocumentMetadata metadata = metadataPersister.FindDocumentByS3Key(s3Key);

            if (metadata == null) {
                LOGGER.warn("No metadata found for S3 key: " + s3Key);
                return Response.status(Response.Status.NOT_FOUND)
                        .entity(Map.of("error", "Document not found"))
                        .build();
            }

            // Create response
            Map<String, Object> response = new HashMap<>();
            response.put("status", metadata.GetStatus().toString());

            if (metadata.GetDocumentId() != null) {
                response.put("documentId", metadata.GetDocumentId());
            }

            if (metadata.GetProcessingError() != null) {
                response.put("error", metadata.GetProcessingError());
            }

            // Add processing progress if available
            if (metadata.GetStatus() == ProcessingStatus.PROCESSING) {
                // You could add more detailed progress tracking here
                response.put("progress", 50); // Example: 50% progress during processing
            } else if (metadata.GetStatus() == ProcessingStatus.COMPLETED) {
                response.put("progress", 100);
            }

            LOGGER.info("Returning status for S3 key " + s3Key + ": " + metadata.GetStatus());
            return Response.ok(response).build();

        } catch (Exception e) {
            LOGGER.error("Failed to get document status: " + e.getMessage(), e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "Failed to get document status: " + e.getMessage()))
                    .build();
        }
    }

    // Request DTO for presigned URL
    public static class PresignedUrlRequest {
        public String fileName;
        public String fileType;
        public Long fileSize;
        public String s3Key;
        public String documentType;

        // Constructors
        public PresignedUrlRequest() {
        }

        public PresignedUrlRequest(String fileName, String fileType, Long fileSize, String s3Key, String documentType) {
            this.fileName = fileName;
            this.fileType = fileType;
            this.fileSize = fileSize;
            this.s3Key = s3Key;
            this.documentType = documentType;
        }
    }
}
