package com.aeros.docsith.service.impl;

import com.aeros.docsith.model.DocumentType;
import com.aeros.docsith.model.FieldDefinition;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.logging.Logger;
import java.util.Set;

/**
 * Service for resolving field name aliases to canonical field names.
 */
@ApplicationScoped
public class FieldAliasResolver {

    private static final Logger LOGGER = Logger.getLogger(FieldAliasResolver.class.getName());
    
    /**
     * Normalize a field name by checking against known aliases in the document type.
     * 
     * @param fieldName The detected field name
     * @param documentType The document type with field alias definitions
     * @return The canonical field name if an alias is found, or the original field name
     */
    public String NormalizeFieldName(String fieldName, DocumentType documentType) {
        if (fieldName == null || documentType == null) {
            return fieldName;
        }
        
        // Check each field in the document type
        for (FieldDefinition fieldDef : documentType.GetFields()) {
            // Check if this is already the canonical name
            if (fieldDef.GetFieldName().equalsIgnoreCase(fieldName)) {
                return fieldDef.GetFieldName(); // Return the exact case as defined
            }
            
            // Check aliases
            Set<String> aliases = fieldDef.GetAliases();
            if (aliases != null) {
                for (String alias : aliases) {
                    if (alias.equalsIgnoreCase(fieldName)) {
                        LOGGER.info(String.format("Normalized field name '%s' to '%s'", 
                                fieldName, fieldDef.GetFieldName()));
                        return fieldDef.GetFieldName();
                    }
                }
            }
        }
        
        // No match found, return original
        return fieldName;
    }
    
    /**
     * Check if a field name is a known field or alias in the document type.
     * 
     * @param fieldName The field name to check
     * @param documentType The document type schema
     * @return True if the field name is recognized, false otherwise
     */
    public boolean IsKnownField(String fieldName, DocumentType documentType) {
        if (fieldName == null || documentType == null) {
            return false;
        }
        
        // Check each field in the document type
        for (FieldDefinition fieldDef : documentType.GetFields()) {
            // Check if this is the canonical name
            if (fieldDef.GetFieldName().equalsIgnoreCase(fieldName)) {
                return true;
            }
            
            // Check aliases
            Set<String> aliases = fieldDef.GetAliases();
            if (aliases != null) {
                for (String alias : aliases) {
                    if (alias.equalsIgnoreCase(fieldName)) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
} 