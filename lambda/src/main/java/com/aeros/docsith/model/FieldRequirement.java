package com.aeros.docsith.model;

/**
 * Enum representing the requirement level for a field in a document type schema.
 * REQUIRED: Field must be present for the document to be considered valid.
 * EXPECTED: Field should be present but the document is still valid without it.
 * OPTIONAL: Field may or may not be present.
 */
public enum FieldRequirement {
    REQUIRED,
    EXPECTED, 
    OPTIONAL
} 