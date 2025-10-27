package com.aeros.docsith.model;

import java.util.List;

/**
 * Represents a document type with its schema and field definitions.
 * Document types are used to define the expected structure and fields
 * for different kinds of documents processed by the system.
 */
public class DocumentType {
    
    private String typeId;
    private String typeName;
    private String description;
    private List<FieldDefinition> fields;
    
    public DocumentType() {
    }
    
    public DocumentType(String typeId, String typeName, String description, List<FieldDefinition> fields) {
        this.typeId = typeId;
        this.typeName = typeName;
        this.description = description;
        this.fields = fields;
    }
    
    public String GetTypeId() {
        return typeId;
    }
    
    public void SetTypeId(String typeId) {
        this.typeId = typeId;
    }
    
    public String GetTypeName() {
        return typeName;
    }
    
    public void SetTypeName(String typeName) {
        this.typeName = typeName;
    }
    
    public String GetDescription() {
        return description;
    }
    
    public void SetDescription(String description) {
        this.description = description;
    }
    
    public List<FieldDefinition> GetFields() {
        return fields;
    }
    
    public void SetFields(List<FieldDefinition> fields) {
        this.fields = fields;
    }
    
    public FieldDefinition FindFieldByName(String fieldName) {
        if (fields == null || fieldName == null) {
            return null;
        }
        
        return fields.stream()
                .filter(field -> fieldName.equals(field.GetFieldName()))
                .findFirst()
                .orElse(null);
    }
} 
