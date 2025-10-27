# C4 Model: Document Intelligence System

## Level 1: System Context

```
┌─────────────────────────────────┐       ┌───────────────────────────────┐
│                                 │       │                               │
│                                 │       │                               │
│          End User               │       │       Technical Admin         │
│                                 │       │                               │
│                                 │       │                               │
└───────────────┬─────────────────┘       └───────────────┬───────────────┘
                │                                         │
                │                                         │
                │                                         │
                │                                         │
                ▼                                         ▼
        ┌─────────────────────────────────────────────────────────┐
        │                                                         │
        │                                                         │
        │             Document Intelligence System                │
        │                                                         │
        │                                                         │
        └────────────────────────┬────────────────────────────────┘
                                 │
                                 │
                                 │
        ┌────────────────────────▼────────────────────────────────┐
        │                                                         │
        │                                                         │
        │          OCRSpace API + LangChain4j Gemini              │
        │                                                         │
        │                                                         │
        └─────────────────────────────────────────────────────────┘
```

### Elements

- **End User**: Uploads documents and searches for document information via web frontend
- **Technical Admin**: Configures document types and monitors system performance
- **Document Intelligence System**: Processes, analyzes, and provides searchable access to documents
- **OCRSpace API + LangChain4j with Google Gemini**: Provides OCR and AI capabilities for document analysis and extraction

### Relationships

- End Users upload documents and search for information using the Document Intelligence System via a web frontend
- Technical Admins configure and monitor the Document Intelligence System
- The Document Intelligence System uses OCRSpace API for text extraction and LangChain4j with Google Gemini for AI-powered document analysis

## Level 2: Container Diagram

```
┌─────────────────────┐                         ┌─────────────────────────┐
│                     │                         │                         │
│    Web Interface    │                         │  API Gateway            │
│    (Future)         │                         │                         │
│                     │                         │                         │
└────────┬────────────┘                         └────────────┬────────────┘
         │                                                   │
         │                                                   │
         │       ┌─────────────────────────────────────────┐ │
         └──────►│                                         │◄┘
                 │     Document Processing Lambda          │
                 │                                         │
                 └───────────────┬─────────────────────────┘
                                 │
                                 │ Uses
                                 ▼
                 ┌─────────────────────────────────────────┐
                 │                                         │
                 │     Query Lambda                        │
                 │                                         │
                 └────┬──────────────────┬────────────────┘
                      │                  │
                      │                  │
┌─────────────────────▼──┐    ┌──────────▼─────────────────┐    ┌──────────────────┐
│                        │    │                            │    │                  │
│      S3 Storage        │    │       DynamoDB             │    │  Amazon Bedrock  │
│                        │    │                            │    │                  │
│                        │    │                            │    │                  │
└────────────────────────┘    └────────────────────────────┘    └──────────────────┘
```

### Elements

- **Web Interface**: Future component for document upload and retrieval (not part of initial implementation)
- **API Gateway**: Entry point for REST API endpoints
- **Document Processing Lambda**: Handles document upload, processing, and AI analysis
- **Query Lambda**: Handles search and retrieval operations
- **S3 Storage**: Stores original and processed documents
- **DynamoDB**: Stores document metadata and extraction results
- **Amazon Bedrock**: Provides AI capabilities for document analysis

### Relationships

- API Gateway routes requests to appropriate Lambda functions
- Document Processing Lambda stores documents in S3 and metadata in DynamoDB
- Document Processing Lambda uses Amazon Bedrock for AI analysis
- Query Lambda retrieves document metadata from DynamoDB and documents from S3

## Level 3: Component Diagram

### Document Processing Lambda

```
                            ┌─────────────────────┐
                            │                     │
                            │    S3 Trigger       │
                            │                     │
                            └──────────┬──────────┘
                                       │
                                       │
                                       ▼
┌──────────────────────┐     ┌─────────────────────┐
│                      │     │                     │
│  Document Type       │◄────┤ Document Processor  │
│  Registry            │     │                     │
│                      │     └──────────┬──────────┘
└──────────┬───────────┘                │
           │                            │
           │                            ▼
           │                  ┌─────────────────────┐
           └─────────────────►│                     │
                              │ Text Extractor      │
                              │                     │
                              └──────────┬──────────┘
                                         │
                                         │
                                         ▼
                              ┌─────────────────────┐     ┌───────────────────────┐
                              │                     │     │                       │
                              │ Field Extractor     │────►│ Field Alias Registry  │
                              │                     │     │                       │
                              └──────────┬──────────┘     └───────────────────────┘
                                         │
                                         │
                                         ▼
                              ┌─────────────────────┐     ┌───────────────────────┐
                              │                     │     │                       │
                              │ AI Processor        │────►│ Bedrock Client        │
                              │                     │     │                       │
                              └──────────┬──────────┘     └───────────────────────┘
                                         │
                                         │
                                         ▼
                              ┌─────────────────────┐
                              │                     │
                              │ Metadata Persister  │
                              │                     │
                              └─────────────────────┘
```

### Query Lambda

```
                            ┌─────────────────────┐
                            │                     │
                            │   API Gateway       │
                            │                     │
                            └──────────┬──────────┘
                                       │
                                       │
                                       ▼
┌──────────────────────┐     ┌─────────────────────┐
│                      │     │                     │
│  Request Router      │◄────┤ API Handler         │
│                      │     │                     │
└──────────┬───────────┘     └─────────────────────┘
           │
           │
           ▼                            
┌──────────────────────┐     ┌─────────────────────┐     ┌───────────────────────┐
│                      │     │                     │     │                       │
│  Document Retriever  │     │ Document Searcher   │     │ Field Alias Registry  │
│                      │     │                     │     │                       │
└──────────┬───────────┘     └──────────┬──────────┘     └───────────────────────┘
           │                            │                           ▲
           │                            │                           │
           ▼                            ▼                           │
┌──────────────────────┐     ┌─────────────────────┐               │
│                      │     │                     │               │
│  S3 Client          │     │ DynamoDB Client     │───────────────┘
│                      │     │                     │
└──────────────────────┘     └─────────────────────┘
```

### Components in Document Processing Lambda

- **S3 Trigger**: Event source that activates processing when documents are uploaded
- **Document Processor**: Coordinates the overall document processing workflow
- **Document Type Registry**: Stores document type schemas and field definitions
- **Text Extractor**: Extracts raw text content from documents
- **Field Extractor**: Identifies and extracts fields based on document type schema
- **Field Alias Registry**: Maps variant field names to canonical field names
- **AI Processor**: Coordinates AI operations with Bedrock
- **Bedrock Client**: Interfaces with Amazon Bedrock API
- **Metadata Persister**: Stores document metadata and extraction results in DynamoDB

### Components in Query Lambda

- **API Handler**: Manages API requests and responses
- **Request Router**: Routes requests to appropriate handlers
- **Document Searcher**: Executes search operations against DynamoDB
- **Document Retriever**: Retrieves documents from S3
- **DynamoDB Client**: Interfaces with DynamoDB
- **S3 Client**: Interfaces with S3
- **Field Alias Registry**: Maps variant field names for search operations

## Level 4: Code Diagram (Key Classes)

### Document Processing Lambda

```java
// Document type and schema classes
class DocumentType {
    String typeId;
    String typeName;
    List<FieldDefinition> fields;
}

class FieldDefinition {
    String fieldName;
    FieldType fieldType;
    FieldRequirement requirement;
    Set<String> aliases;
    ValidationRules validationRules;
}

enum FieldRequirement {
    REQUIRED, EXPECTED, OPTIONAL
}

// Processing classes
class DocumentProcessor {
    void processDocument(S3Event event);
    String extractDocumentText(S3Object document);
    Map<String, Object> extractFields(String documentType, String text);
    void persistMetadata(DocumentMetadata metadata);
}

class BedrockClient {
    String generateSummary(String text);
    List<Entity> extractEntities(String text);
    Map<String, Object> extractTypeSpecificFields(String documentType, String text);
}

class FieldAliasResolver {
    String normalizeFieldName(String detectedFieldName);
    void addAlias(String canonicalName, String alias);
}

class ConfidenceScorer {
    double calculateConfidence(String fieldName, Object value, ValidationRules rules);
    Map<String, Double> scoreAllFields(Map<String, Object> extractedFields);
}
```

### Query Lambda

```java
// API Handler classes
class DocumentApiHandler {
    APIGatewayProxyResponse handleRequest(APIGatewayProxyRequestEvent event);
    APIGatewayProxyResponse handleUpload(APIGatewayProxyRequestEvent event);
    APIGatewayProxyResponse handleSearch(APIGatewayProxyRequestEvent event);
    APIGatewayProxyResponse handleRetrieve(APIGatewayProxyRequestEvent event);
}

// Search classes
class DocumentSearcher {
    List<DocumentMetadata> searchByContent(String query);
    List<DocumentMetadata> searchByField(String fieldName, Object value);
    List<DocumentMetadata> searchByDocumentType(String documentType);
    List<DocumentMetadata> advancedSearch(SearchCriteria criteria);
}

class DocumentRetriever {
    S3Object getDocument(String documentId);
    URL generatePresignedUrl(String documentId);
}

// Data model classes
class DocumentMetadata {
    String documentId;
    String documentType;
    String fileName;
    Long fileSize;
    Date uploadDate;
    Date processedDate;
    String summary;
    List<Entity> entities;
    Map<String, Object> extractedFields;
    Map<String, Double> confidenceScores;
}

class SearchCriteria {
    String documentType;
    Map<String, Object> fieldCriteria;
    DateRange dateRange;
    String contentQuery;
    List<String> entityFilter;
}
```

## Key Design Decisions in C4 Context

1. **Separation of Processing and Query**: Two distinct Lambda functions handle document processing and querying to
   optimize for their different workload patterns.

2. **Document Type System**: The Document Type Registry and Field Alias Registry enable type-specific processing and
   field name normalization.

3. **AI Integration**: Bedrock Client encapsulates all AI operations, making it easy to extend with additional
   capabilities.

4. **Confidence Scoring**: ConfidenceScorer provides quality metrics for extracted fields, enhancing the system's
   reliability.

5. **Flexible Search**: SearchCriteria enables complex, multi-faceted searches across document types and fields.

## Technology Stack

- **Runtime Environment**: AWS Lambda with Quarkus
- **API Layer**: AWS API Gateway
- **Data Storage**: Amazon S3 and DynamoDB
- **AI Services**: Amazon Bedrock
- **Infrastructure as Code**: AWS CDK

This C4 model provides a comprehensive view of the Document Intelligence System architecture, from high-level context to
detailed component design.
