package com.aeros.docsith.model;

/**
 * Represents an entity extracted from a document.
 * Entities can be people, organizations, locations, or other significant items.
 */
public class Entity {
    
    private String text;
    private EntityType type;
    private int startOffset;
    private int endOffset;
    private double confidence;
    
    public Entity() {
    }
    
    public Entity(String text, EntityType type, int startOffset, int endOffset, double confidence) {
        this.text = text;
        this.type = type;
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.confidence = confidence;
    }
    
    public String GetText() {
        return text;
    }
    
    public void SetText(String text) {
        this.text = text;
    }
    
    public EntityType GetType() {
        return type;
    }
    
    public void SetType(EntityType type) {
        this.type = type;
    }
    
    public int GetStartOffset() {
        return startOffset;
    }
    
    public void SetStartOffset(int startOffset) {
        this.startOffset = startOffset;
    }
    
    public int GetEndOffset() {
        return endOffset;
    }
    
    public void SetEndOffset(int endOffset) {
        this.endOffset = endOffset;
    }
    
    public double GetConfidence() {
        return confidence;
    }
    
    public void SetConfidence(double confidence) {
        this.confidence = confidence;
    }
    
    @Override
    public String toString() {
        return String.format("%s (%s) [%.2f]", text, type, confidence);
    }
} 