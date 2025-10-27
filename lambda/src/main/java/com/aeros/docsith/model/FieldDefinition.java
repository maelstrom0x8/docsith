package com.aeros.docsith.model;

import java.util.HashSet;
import java.util.Set;

/**
 * Defines a field within a document type schema.
 * Each field has a name, type, requirement level, and possibly aliases.
 */
public class FieldDefinition {
    
    private String fieldName;
    private FieldType fieldType;
    private FieldRequirement requirement;
    private Set<String> aliases;
    private ValidationRules validationRules;
    
    public FieldDefinition() {
        this.aliases = new HashSet<>();
    }
    
    public FieldDefinition(String fieldName, FieldType fieldType, FieldRequirement requirement) {
        this.fieldName = fieldName;
        this.fieldType = fieldType;
        this.requirement = requirement;
        this.aliases = new HashSet<>();
    }
    
    public FieldDefinition(String fieldName, FieldType fieldType, FieldRequirement requirement, 
                          Set<String> aliases, ValidationRules validationRules) {
        this.fieldName = fieldName;
        this.fieldType = fieldType;
        this.requirement = requirement;
        this.aliases = aliases != null ? aliases : new HashSet<>();
        this.validationRules = validationRules;
    }
    
    public String GetFieldName() {
        return fieldName;
    }
    
    public void SetFieldName(String fieldName) {
        this.fieldName = fieldName;
    }
    
    public FieldType GetFieldType() {
        return fieldType;
    }
    
    public void SetFieldType(FieldType fieldType) {
        this.fieldType = fieldType;
    }
    
    public FieldRequirement GetRequirement() {
        return requirement;
    }
    
    public void SetRequirement(FieldRequirement requirement) {
        this.requirement = requirement;
    }
    
    public Set<String> GetAliases() {
        return aliases;
    }
    
    public void SetAliases(Set<String> aliases) {
        this.aliases = aliases;
    }
    
    public void AddAlias(String alias) {
        if (this.aliases == null) {
            this.aliases = new HashSet<>();
        }
        this.aliases.add(alias);
    }
    
    public ValidationRules GetValidationRules() {
        return validationRules;
    }
    
    public void SetValidationRules(ValidationRules validationRules) {
        this.validationRules = validationRules;
    }
    
    public boolean IsRequired() {
        return FieldRequirement.REQUIRED.equals(this.requirement);
    }
    
    public boolean IsExpected() {
        return FieldRequirement.EXPECTED.equals(this.requirement);
    }
    
    public boolean IsOptional() {
        return FieldRequirement.OPTIONAL.equals(this.requirement);
    }
} 
