package com.aeros.docsith.service.impl;

import com.aeros.docsith.service.OCRSpaceService;
import com.aeros.docsith.service.TextExtractor;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;


@ApplicationScoped
public class OCRSpaceTextExtractor implements TextExtractor {

    private static final Logger LOGGER = Logger.getLogger(OCRSpaceTextExtractor.class);

    private final S3Client s3Client;

    @RestClient
    private OCRSpaceService ocrSpaceService;

    @Inject
    public OCRSpaceTextExtractor(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String ExtractText(String bucket, String key) {
        if (!isOCRSupportedFile(key)) {
            LOGGER.warn("File format not supported by OCR: " + key);
            return null;
        }

        try {
            // Generate presigned URL for the S3 object that OCRSpace can access
            String presignedUrl = generatePresignedUrl(bucket, key);

            // Prepare OCRSpace API parameters
            Map<String, String> params = new HashMap<>();
            params.put("url", presignedUrl);
            params.put("apikey", getOCRSpaceApiKey());
            params.put("language", "eng");
            params.put("isOverlayRequired", "false");
            params.put("detectOrientation", "true");
            params.put("scale", "true");
            params.put("isTable", "true");
            params.put("OCREngine", "2"); // Use OCR Engine 2 for better accuracy

            // Call OCRSpace API
            OCRSpaceService.OCRResponse response = ocrSpaceService.ParseImage(params);

            if (response.IsErroredOnProcessing()) {
                LOGGER.error("OCRSpace API error: " + response.ErrorMessage());
                return null;
            }

            if (response.ParsedResults() == null || response.ParsedResults().isEmpty()) {
                LOGGER.warn("No text extracted from document: " + key);
                return "";
            }

            // Extract text from the first parsed result
            OCRSpaceService.ParsedResult firstResult = response.ParsedResults().get(0);
            if (firstResult.FileParseExitCode() != 1) {
                LOGGER.error("OCR parsing failed for document: " + key + ", Error: " + firstResult.ErrorMessage());
                return null;
            }

            String extractedText = firstResult.ParsedText();
            LOGGER.info(String.format("Successfully extracted %d characters of text from %s using OCR",
                    extractedText != null ? extractedText.length() : 0, key));

            return extractedText;

        } catch (Exception e) {
            LOGGER.error("Error extracting text using OCRSpace: " + e.getMessage(), e);
            return null;
        }
    }

    private boolean isOCRSupportedFile(String key) {
        if (key == null) {
            return false;
        }

        String lowerKey = key.toLowerCase();
        return lowerKey.endsWith(".pdf") ||
                lowerKey.endsWith(".png") ||
                lowerKey.endsWith(".jpg") ||
                lowerKey.endsWith(".jpeg") ||
                lowerKey.endsWith(".gif") ||
                lowerKey.endsWith(".bmp") ||
                lowerKey.endsWith(".tiff") ||
                lowerKey.endsWith(".tif");
    }

    private String generatePresignedUrl(String bucket, String key) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();


            URL presignedUrl = s3Client.utilities().getUrl(builder -> builder
                    .bucket(bucket)
                    .key(key));

            return presignedUrl.toString();
        } catch (Exception e) {
            LOGGER.error("Error generating presigned URL: " + e.getMessage(), e);
            throw new RuntimeException("Failed to generate presigned URL for OCR processing", e);
        }
    }

    private String getOCRSpaceApiKey() {
        String apiKey = System.getenv("OCRSPACE_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            LOGGER.error("OCRSPACE_API_KEY environment variable is not set");
            throw new IllegalStateException("OCRSPACE_API_KEY environment variable is required");
        }
        return apiKey;
    }
}
