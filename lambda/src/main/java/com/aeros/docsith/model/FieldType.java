package com.aeros.docsith.model;

/**
 * Enum representing the data type of a field in a document type schema.
 * This helps in validation and formatting of extracted field values.
 */
public enum FieldType {
    TEXT,
    NUMBER,
    DATE,
    BOOLEAN,
    CURRENCY,
    EMAIL,
    PHONE,
    ADDRESS,
    PERSON_NAME,
    ORGANIZATION,
    ID_NUMBER,
    CUSTOM
} 