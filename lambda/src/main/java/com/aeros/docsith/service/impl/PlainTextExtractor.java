package com.aeros.docsith.service.impl;

import com.aeros.docsith.service.TextExtractor;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Implementation of TextExtractor for plain text documents.
 */
@ApplicationScoped
public class PlainTextExtractor implements TextExtractor {

    private static final Logger LOGGER = Logger.getLogger(PlainTextExtractor.class.getName());

    private final S3Client s3Client;

    @Inject
    public PlainTextExtractor(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String ExtractText(String bucket, String key) {
        if (!isTextFile(key)) {
            LOGGER.warning("File is not a text file: " + key);
            return null;
        }

        try (InputStream textStream = s3Client.getObject(GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build())) {
            
            String content = new BufferedReader(new InputStreamReader(textStream))
                    .lines()
                    .collect(Collectors.joining("\n"));
                    
            LOGGER.info(String.format("Successfully extracted %d characters of text", content.length()));
            return content;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to extract text from text file", e);
            return null;
        }
    }

    private boolean isTextFile(String key) {
        if (key == null) {
            return false;
        }
        
        String lowercaseKey = key.toLowerCase();
        return lowercaseKey.endsWith(".txt") || 
               lowercaseKey.endsWith(".text") || 
               lowercaseKey.endsWith(".md") || 
               lowercaseKey.endsWith(".json") || 
               lowercaseKey.endsWith(".xml") ||
               lowercaseKey.endsWith(".csv");
    }
} 