package com.aeros.docsith.service.impl;

import com.aeros.docsith.model.Entity;
import com.aeros.docsith.model.EntityType;
import com.aeros.docsith.service.GeminiAiProcessor;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import org.jboss.logging.Logger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementation of GeminiAiProcessor using LangChain4j with Google Gemini.
 */
@ApplicationScoped
public class GeminiAiProcessorImpl implements GeminiAiProcessor {

    private static final Logger LOGGER = Logger.getLogger(GeminiAiProcessorImpl.class);

    private final ChatLanguageModel chatModel;

    @Inject
    public GeminiAiProcessorImpl() {
        String apiKey = System.getenv("GOOGLE_AI_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            LOGGER.error("GOOGLE_AI_API_KEY environment variable is not set");
            throw new IllegalStateException("GOOGLE_AI_API_KEY environment variable is required");
        }

        this.chatModel = GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName("gemini-1.5-flash")
                .build();

        LOGGER.info("GeminiAiProcessor initialized with Google Gemini model");
    }

    @Override
    public String GenerateSummary(String text) {
        try {
            String prompt = "Please provide a concise summary (1-3 paragraphs) of the following document content. " +
                    "Focus on the key points, main topics, and important information:\n\n" + text;

            String response = chatModel.generate(prompt);
            LOGGER.debug("Generated summary for document text");
            return response;
        } catch (Exception e) {
            LOGGER.error("Error generating summary: " + e.getMessage(), e);
            return "Summary generation failed: " + e.getMessage();
        }
    }

    @Override
    public List<Entity> ExtractEntities(String text) {
        try {
            String prompt = "Extract named entities from the following text. " +
                    "Return them in the format: ENTITY_TYPE: Entity Name, one per line. " +
                    "Use these entity types: PERSON, ORGANIZATION, LOCATION, DATE, MONEY, MISC. " +
                    "Text:\n\n" + text;

            String response = chatModel.generate(prompt);
            List<Entity> entities = parseEntitiesFromResponse(response);

            LOGGER.debug(String.format("Extracted %d entities from document", entities.size()));
            return entities;
        } catch (Exception e) {
            LOGGER.error("Error extracting entities: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public SimpleEntry<Map<String, Object>, Map<String, Double>> ExtractTypeSpecificFields(String text,
            String documentType) {
        try {
            String prompt = GenerateTypeSpecificPrompt(text, documentType);
            String response = chatModel.generate(prompt);

            Map<String, Object> fields = parseFieldsFromResponse(response);
            Map<String, Double> confidenceScores = generateConfidenceScores(fields);

            LOGGER.debug(String.format("Extracted %d fields for document type: %s", fields.size(), documentType));
            return new SimpleEntry<>(fields, confidenceScores);
        } catch (Exception e) {
            LOGGER.error("Error extracting type-specific fields: " + e.getMessage(), e);
            return new SimpleEntry<>(new HashMap<>(), new HashMap<>());
        }
    }

    @Override
    public String GenerateTypeSpecificPrompt(String text, String documentType) {
        String basePrompt = "Extract relevant fields from the following " + documentType + " document. " +
                "Return the results in the format: FIELD_NAME: Value, one per line. " +
                "Only extract fields that are clearly present in the document. ";

        switch (documentType.toLowerCase()) {
            case "invoice":
                return basePrompt
                        + "Look for: INVOICE_NUMBER, DATE, VENDOR_NAME, TOTAL_AMOUNT, TAX_AMOUNT, DUE_DATE, CUSTOMER_NAME.\n\n"
                        + text;
            case "contract":
                return basePrompt
                        + "Look for: CONTRACT_NUMBER, PARTIES, EFFECTIVE_DATE, EXPIRATION_DATE, VALUE, TERMS.\n\n"
                        + text;
            case "receipt":
                return basePrompt + "Look for: MERCHANT_NAME, DATE, TOTAL_AMOUNT, PAYMENT_METHOD, ITEMS.\n\n" + text;
            case "id_document":
                return basePrompt
                        + "Look for: DOCUMENT_TYPE, NAME, DATE_OF_BIRTH, ID_NUMBER, EXPIRATION_DATE, ISSUING_AUTHORITY.\n\n"
                        + text;
            default:
                return basePrompt + "Extract any key-value pairs that seem important.\n\n" + text;
        }
    }

    private List<Entity> parseEntitiesFromResponse(String response) {
        List<Entity> entities = new ArrayList<>();
        String[] lines = response.split("\n");

        Pattern pattern = Pattern.compile("^(\\w+):\\s*(.+)$");

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.trim());
            if (matcher.matches()) {
                String type = matcher.group(1);
                String value = matcher.group(2);

                Entity entity = new Entity();
                entity.SetType(EntityType.valueOf(type.toUpperCase()));
                entity.SetText(value);
                entity.SetConfidence(0.8); // Default confidence
                entities.add(entity);
            }
        }

        return entities;
    }

    private Map<String, Object> parseFieldsFromResponse(String response) {
        Map<String, Object> fields = new HashMap<>();
        String[] lines = response.split("\n");

        Pattern pattern = Pattern.compile("^([^:]+):\\s*(.+)$");

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.trim());
            if (matcher.matches()) {
                String fieldName = matcher.group(1).trim();
                String fieldValue = matcher.group(2).trim();
                fields.put(fieldName, fieldValue);
            }
        }

        return fields;
    }

    private Map<String, Double> generateConfidenceScores(Map<String, Object> fields) {
        Map<String, Double> confidenceScores = new HashMap<>();

        // Simple confidence scoring based on field value characteristics
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            String value = entry.getValue().toString();
            double confidence = 0.7; // Base confidence

            // Increase confidence for structured data patterns
            if (value.matches("\\d{4}-\\d{2}-\\d{2}")) { // Date pattern
                confidence = 0.9;
            } else if (value.matches("\\$[\\d,]+\\.\\d{2}")) { // Money pattern
                confidence = 0.9;
            } else if (value.matches("\\d+")) { // Number pattern
                confidence = 0.85;
            } else if (value.length() > 20) { // Longer values might be less reliable
                confidence = 0.6;
            }

            confidenceScores.put(entry.getKey(), confidence);
        }

        return confidenceScores;
    }
}
