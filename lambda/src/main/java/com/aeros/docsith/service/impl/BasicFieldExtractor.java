package com.aeros.docsith.service.impl;

import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.model.FieldDefinition;
import com.aeros.docsith.service.FieldExtractor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Basic implementation of FieldExtractor that uses regex patterns to extract fields.
 */
@ApplicationScoped
public class BasicFieldExtractor implements FieldExtractor {

    private static final Logger LOGGER = Logger.getLogger(BasicFieldExtractor.class.getName());
    
    private final FieldAliasResolver aliasResolver;
    
    @Inject
    public BasicFieldExtractor(FieldAliasResolver aliasResolver) {
        this.aliasResolver = aliasResolver;
    }

    @Override
    public SimpleEntry<Map<String, Object>, Map<String, Double>> ExtractFields(String text, DocumentType documentType) {
        if (text == null || documentType == null) {
            return new SimpleEntry<>(new HashMap<>(), new HashMap<>());
        }
        
        Map<String, Object> extractedFields = new HashMap<>();
        Map<String, Double> confidenceScores = new HashMap<>();
        
        // Try to extract each field defined in the document type
        for (FieldDefinition field : documentType.GetFields()) {
            String fieldName = field.GetFieldName();
            
            // Skip if we've already found this field
            if (extractedFields.containsKey(fieldName)) {
                continue;
            }
            
            // Try simple pattern matching based on field name
            SimpleEntry<Object, Double> result = ExtractFieldByPattern(text, field);
            if (result != null) {
                extractedFields.put(fieldName, result.getKey());
                confidenceScores.put(fieldName, result.getValue());
                LOGGER.info(String.format("Extracted field '%s' with confidence %.2f", 
                        fieldName, result.getValue()));
            } else if (field.IsRequired()) {
                // For required fields that weren't found, add a placeholder with low confidence
                LOGGER.warning(String.format("Required field '%s' could not be extracted", fieldName));
                extractedFields.put(fieldName, null);
                confidenceScores.put(fieldName, 0.0);
            }
        }
        
        return new SimpleEntry<>(extractedFields, confidenceScores);
    }

    @Override
    public String NormalizeFieldName(String fieldName, DocumentType documentType) {
        return aliasResolver.NormalizeFieldName(fieldName, documentType);
    }
    
    /**
     * Try to extract a field value using pattern matching.
     * 
     * @param text The document text
     * @param field The field definition
     * @return A pair containing the extracted value and confidence score, or null if not found
     */
    private SimpleEntry<Object, Double> ExtractFieldByPattern(String text, FieldDefinition field) {
        // Check for custom validation rules with regex patterns
        if (field.GetValidationRules() != null && field.GetValidationRules().GetRegex() != null) {
            SimpleEntry<Object, Double> result = ExtractWithRegex(text, field.GetFieldName(), 
                    field.GetValidationRules().GetRegex());
            if (result != null) {
                return result;
            }
        }
        
        // Try with field name pattern (e.g., "Field Name: value")
        SimpleEntry<Object, Double> result = ExtractWithFieldNamePattern(text, field.GetFieldName());
        if (result != null) {
            return result;
        }
        
        // Try aliases if any
        if (field.GetAliases() != null) {
            for (String alias : field.GetAliases()) {
                result = ExtractWithFieldNamePattern(text, alias);
                if (result != null) {
                    // Lower confidence for alias matches
                    return new SimpleEntry<>(result.getKey(), result.getValue() * 0.9);
                }
            }
        }
        
        return null;
    }
    
    /**
     * Extract a field value using a specific regex pattern.
     * 
     * @param text The document text
     * @param fieldName The field name (for logging)
     * @param regex The regex pattern to use
     * @return A pair containing the extracted value and confidence score, or null if not found
     */
    private SimpleEntry<Object, Double> ExtractWithRegex(String text, String fieldName, String regex) {
        try {
            Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(text);
            
            if (matcher.find()) {
                String value = matcher.groupCount() > 0 ? matcher.group(1) : matcher.group();
                // High confidence for explicit regex matches
                return new SimpleEntry<>(value.trim(), 0.9);
            }
        } catch (Exception e) {
            LOGGER.warning(String.format("Error applying regex pattern for field '%s': %s", 
                    fieldName, e.getMessage()));
        }
        
        return null;
    }
    
    /**
     * Extract a field using a pattern like "Field Name: value".
     * 
     * @param text The document text
     * @param fieldName The field name to search for
     * @return A pair containing the extracted value and confidence score, or null if not found
     */
    private SimpleEntry<Object, Double> ExtractWithFieldNamePattern(String text, String fieldName) {
        // Create pattern like "Field Name:?\s*(.*?)(?:\n|$)"
        String escapedFieldName = Pattern.quote(fieldName);
        String patternStr = "(?i)" + escapedFieldName + ":?\\s*(.+?)(?:\\n|$)";
        
        try {
            Pattern pattern = Pattern.compile(patternStr);
            Matcher matcher = pattern.matcher(text);
            
            if (matcher.find()) {
                String value = matcher.group(1).trim();
                // Medium confidence for field name pattern matches
                return new SimpleEntry<>(value, 0.7);
            }
        } catch (Exception e) {
            LOGGER.warning(String.format("Error extracting field '%s': %s", 
                    fieldName, e.getMessage()));
        }
        
        return null;
    }
} 