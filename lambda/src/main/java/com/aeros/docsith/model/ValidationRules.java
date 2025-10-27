package com.aeros.docsith.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents validation rules for a field in a document type schema.
 * These rules are used to validate the values extracted from documents.
 */
public class ValidationRules {
    
    private String regex;
    private Integer minLength;
    private Integer maxLength;
    private Double minValue;
    private Double maxValue;
    private String format;
    private Map<String, Object> customRules;
    
    public ValidationRules() {
        this.customRules = new HashMap<>();
    }
    
    public ValidationRules(String regex, Integer minLength, Integer maxLength,
                          Double minValue, Double maxValue, String format) {
        this.regex = regex;
        this.minLength = minLength;
        this.maxLength = maxLength;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.format = format;
        this.customRules = new HashMap<>();
    }
    
    public String GetRegex() {
        return regex;
    }
    
    public void SetRegex(String regex) {
        this.regex = regex;
    }
    
    public Integer GetMinLength() {
        return minLength;
    }
    
    public void SetMinLength(Integer minLength) {
        this.minLength = minLength;
    }
    
    public Integer GetMaxLength() {
        return maxLength;
    }
    
    public void SetMaxLength(Integer maxLength) {
        this.maxLength = maxLength;
    }
    
    public Double GetMinValue() {
        return minValue;
    }
    
    public void SetMinValue(Double minValue) {
        this.minValue = minValue;
    }
    
    public Double GetMaxValue() {
        return maxValue;
    }
    
    public void SetMaxValue(Double maxValue) {
        this.maxValue = maxValue;
    }
    
    public String GetFormat() {
        return format;
    }
    
    public void SetFormat(String format) {
        this.format = format;
    }
    
    public Map<String, Object> GetCustomRules() {
        return customRules;
    }
    
    public void SetCustomRules(Map<String, Object> customRules) {
        this.customRules = customRules;
    }
    
    public void AddCustomRule(String key, Object value) {
        if (this.customRules == null) {
            this.customRules = new HashMap<>();
        }
        this.customRules.put(key, value);
    }
    
    public boolean Validate(String value) {
        if (value == null) {
            return false;
        }
        
        boolean valid = true;
        
        // Check regex if defined
        if (regex != null && !value.matches(regex)) {
            valid = false;
        }
        
        // Check length constraints
        if (minLength != null && value.length() < minLength) {
            valid = false;
        }
        
        if (maxLength != null && value.length() > maxLength) {
            valid = false;
        }
        
        // @TODO validation could be added here for specific field types
        
        return valid;
    }
} 
