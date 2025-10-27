package com.aeros.docsith.service.impl;

import com.aeros.docsith.service.TextExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Implementation of TextExtractor for PDF documents.
 */
@ApplicationScoped
public class PdfTextExtractor implements TextExtractor {

    private static final Logger LOGGER = Logger.getLogger(PdfTextExtractor.class.getName());

    private final S3Client s3Client;

    @Inject
    public PdfTextExtractor(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String ExtractText(String bucket, String key) {
        if (!isPdfFile(key)) {
            LOGGER.warning("File is not a PDF: " + key);
            return null;
        }

        try (InputStream pdfStream = s3Client.getObject(GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build())) {
            
            PDDocument document = PDDocument.load(pdfStream);
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                String text = stripper.getText(document);
                LOGGER.info(String.format("Successfully extracted %d characters of text from PDF", text.length()));
                return text;
            } finally {
                document.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to extract text from PDF document", e);
            return null;
        }
    }

    private boolean isPdfFile(String key) {
        return key != null && key.toLowerCase().endsWith(".pdf");
    }
} 