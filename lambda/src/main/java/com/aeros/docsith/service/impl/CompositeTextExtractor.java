package com.aeros.docsith.service.impl;

import com.aeros.docsith.service.TextExtractor;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * Composite implementation of TextExtractor that delegates to specific
 * extractors based on file type.
 * Now uses OCRSpace for document and image processing.
 */
@Alternative
@Priority(1)
@ApplicationScoped
public class CompositeTextExtractor implements TextExtractor {

    private static final Logger LOGGER = Logger.getLogger(CompositeTextExtractor.class);

    private final OCRSpaceTextExtractor ocrExtractor;
    private final PlainTextExtractor textExtractor;

    @Inject
    public CompositeTextExtractor(OCRSpaceTextExtractor ocrExtractor, PlainTextExtractor textExtractor) {
        this.ocrExtractor = ocrExtractor;
        this.textExtractor = textExtractor;
    }

    @Override
    public String ExtractText(String bucket, String key) {
        if (key == null) {
            LOGGER.warn("Cannot extract text from null key");
            return null;
        }

        String lowerKey = key.toLowerCase();

        // Use OCR for PDF files and images
        if (lowerKey.endsWith(".pdf") ||
                lowerKey.endsWith(".png") ||
                lowerKey.endsWith(".jpg") ||
                lowerKey.endsWith(".jpeg") ||
                lowerKey.endsWith(".gif") ||
                lowerKey.endsWith(".bmp") ||
                lowerKey.endsWith(".tiff") ||
                lowerKey.endsWith(".tif")) {
            LOGGER.info("Using OCR extractor for " + key);
            return ocrExtractor.ExtractText(bucket, key);
        }

        // Use plain text extractor for text-based files
        if (lowerKey.endsWith(".txt") ||
                lowerKey.endsWith(".text") ||
                lowerKey.endsWith(".md") ||
                lowerKey.endsWith(".json") ||
                lowerKey.endsWith(".xml") ||
                lowerKey.endsWith(".csv")) {
            LOGGER.info("Using plain text extractor for " + key);
            return textExtractor.ExtractText(bucket, key);
        }

        // Unsupported format
        LOGGER.warn("Unsupported document format for key: " + key);
        return null;
    }
}