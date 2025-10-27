# Architecture Decision Record: AI-Powered Document processing System

## Status

Accepted

## Date

2025-06-19

## Context

Organizations deal with large volumes of unstructured documents that contain valuable information. Manual processing of
these documents is time-consuming, error-prone, and doesn't scale. We need an intelligent, automated system that can
extract, analyze, and enrich document content to make it searchable, actionable, and insightful.

## Decision

We will build a serverless, AI-powered document processing system using AWS Lambda as the core compute service. The
system will process uploaded documents, extract text and structural information, apply AI/ML for content enrichment,
store metadata for retrieval, and provide a comprehensive API for interacting with the processed documents.

## Architecture Overview

```
┌─────────┐     ┌───────────┐     ┌──────────────────────────────────────┐
│Frontend │     │   S3      │     │            Document                  │
│ Upload  │────▶│  Bucket   │────▶│            Processing                │
└─────────┘     └───────────┘     │            Lambda                    │
                                  └──────────────────────────────────────┘
                                               │
                                               │ Uses OCR + AI
                                               ▼
                                  ┌───────────────────────┐
                                  │    OCRSpace API       │
                                  │         +             │
                                  │   LangChain4j Gemini  │
                                  └───────────────────────┘
                                               │
                                               │ Stores
                                               ▼
┌─────────┐                       ┌──────────────────────┐
│Frontend │                       │      Document        │
│   UI    │◀──────┬──────────────▶│      Metadata        │
└─────────┘       │               │      DynamoDB        │
    │             │               └──────────────────────┘
    │             │                          ▲
    ▼             │                          │
┌─────────────────┴──┐                       │
│      Query         │                       │
│      Lambda        │───────────────────────┘
└────────────────────┘
```

## System Components

### 1. Document Processing

- **S3 Bucket**: Storage for uploaded documents and extracted text
- **S3 Event Trigger**: Initiates the document processing pipeline
- **Document Processing Lambda**:
    - Validates document format (PDF, images, text initially)
    - Uses OCRSpace API for text extraction from documents and images
    - Integrates with LangChain4j and Google Gemini for AI analysis
    - Stores metadata in DynamoDB

### 2. Document Type System

- **Schema Registry**: Defines expected fields for each document type
- **Field Requirement Levels**: REQUIRED, EXPECTED, OPTIONAL classification
- **Field Alias System**: Maps variant field names to canonical field names
- **Validation Rules**: Type-specific validation logic for extracted data

### 3. AI Capabilities (via LangChain4j + Google Gemini)

- **Document Summarization**: Generates concise summaries of document content
- **Entity Extraction**: Identifies key entities (people, organizations, locations)
- **Type-Specific Extraction**: Custom prompts based on document type schemas
- **Field Name Normalization**: Handles variations in terminology across similar documents

### 3. Data Storage

- **Document Metadata DynamoDB**:
    - Single-table design with optimized access patterns
    - Stores document metadata and AI analysis results
    - Indexed for efficient queries
- **S3 for Document Content**: Stores original and processed documents

### 4. API Layer

- **Frontend Web Application**: React-based UI with Material 3 design for document upload and search
- **Query Lambda**: Handles API requests and interacts with DynamoDB

## User Stories

### Document Upload and Processing

1. **As a user, I want to upload PDF and text documents so they can be analyzed and made searchable.**
    - Acceptance Criteria:
        - System accepts PDF and text formats
        - User receives confirmation of upload with document ID
        - Processing status is trackable

### Document Analysis

2. **As a user, I want documents to be automatically summarized so I can understand their content at a glance.**
    - Acceptance Criteria:
        - System generates concise summaries (1-3 paragraphs)
        - Summaries capture key points of the document
        - Summaries are stored with document metadata

3. **As an analyst, I want key entities (people, organizations, locations) automatically extracted from documents.**
    - Acceptance Criteria:
        - Entities correctly identified with reasonable accuracy
        - Entities categorized by type
        - Entity information stored with document metadata

### Document Retrieval

4. **As a user, I want to search for documents based on their content, document type, and extracted fields.**
    - Acceptance Criteria:
        - System returns relevant results based on search terms
        - Results include document summaries
        - User can filter by document type and extracted fields
        - Search works with field aliases (e.g., searching for "ID" finds "ID Number")

5. **As a user, I want to retrieve the full content of documents I've found through search.**
    - Acceptance Criteria:
        - Original document available for download
        - Document retrieval is secure
        - Document loads quickly

6. **As an analyst, I want to see the confidence scores for extracted fields so I can identify potential extraction
   errors.**
    - Acceptance Criteria:
        - Confidence metrics displayed for each extracted field
        - Visual indicators highlight potentially problematic extractions
        - Option to view raw text for verification

## Data Flow

### Document Processing Flow

1. User uploads document via web frontend directly to S3, specifying document type
2. S3 event triggers Document Processing Lambda
3. Lambda identifies document type and loads appropriate schema definition
4. Lambda validates document format and extracts text content using OCRSpace API
5. Lambda generates type-specific prompts for LangChain4j with Google Gemini based on schema
6. Lambda calls LangChain4j with Google Gemini for:
    - Document summarization
    - Entity extraction
    - Type-specific field extraction based on schema
7. Lambda normalizes extracted field names using alias registry
8. Lambda validates extracted fields against schema requirements
9. Lambda assigns confidence scores to extracted fields
10. Lambda stores original document and extracted text in S3
11. Lambda stores structured metadata and AI analysis results in DynamoDB
12. Lambda returns a processing success response with confidence metrics

### Search and Retrieval Flow

1. User submits search query via frontend web application
2. Frontend calls Query Lambda via API endpoints
3. Query Lambda searches DynamoDB using efficient indexes
4. Relevant document metadata returned to frontend
5. User can request full document content from S3 via signed URL

## Technical Decisions

### Focused Lambda Architecture

**Decision**: Use just two Lambda functions (Processing and Query)
**Rationale**:

- Simplifies development and testing for hackathon timeline
- Reduces coordination complexity between components
- Easier to debug and demonstrate functionality
- Still maintains separation of core concerns

### Single-Table DynamoDB Design with Document Type Schema

**Decision**: Use a single, well-designed DynamoDB table with document type schemas
**Rationale**:

- Efficient for the focused query patterns needed
- Supports document type-specific field storage and querying
- Schema flexibility with required, expected, and optional fields
- Field name normalization through alias system
- Confidence scoring for extraction quality assessment

### LangChain4j with Google Gemini for AI/ML with Type-Specific Processing

**Decision**: Focus on document summarization, entity extraction, and type-specific field extraction using LangChain4j and Google Gemini
**Rationale**:

- High-impact features with clear demonstration value
- Type-specific prompts enhance extraction accuracy
- Intelligent field name normalization handles real-world document variations
- Confidence scoring provides quality metrics for extracted data
- Shows sophisticated understanding of document processing challenges

## Security Considerations

1. **Data Encryption**:
    - All documents encrypted at rest in S3
    - All data encrypted in transit between services
    - KMS for key management

2. **Authentication & Authorization**:
    - API Gateway authentication for user management
    - IAM roles for Lambda execution
    - Basic access control for documents

3. **Data Privacy**:
    - PII detection capabilities via Bedrock
    - Document access logging

## Cost Optimization

1. **Lambda Optimization**:
    - Appropriate memory allocation based on document complexity
    - Function timeout tuning for cost-performance balance
    - Lambda SnapStart for Java functions to improve cold start

2. **Storage Optimization**:
    - S3 lifecycle policies for document archival
    - DynamoDB provisioned capacity based on expected load
    - Efficient use of DynamoDB indexes

## Implementation Strategy

### Build Phases

1. **Phase 1: Document Upload and Storage**
    - Configure S3 bucket with appropriate permissions
    - Implement Document Processing Lambda with S3 trigger
    - Set up basic document validation and metadata extraction
    - Create DynamoDB table with optimized schema

2. **Phase 2: Document Type System**
    - Define schema registry for initial document types
    - Implement document type selection in upload process
    - Create field requirement levels (REQUIRED, EXPECTED, OPTIONAL)
    - Build field alias registry for handling terminology variations

3. **Phase 3: AI Integration**
    - Integrate LangChain4j with Google Gemini for document summarization
    - Implement entity extraction functionality
    - Create type-specific extraction prompts based on document schemas
    - Develop field name normalization system
    - Implement confidence scoring for extracted fields
    - Store AI-generated insights in DynamoDB
    - Handle processing errors gracefully

4. **Phase 4: Frontend and Search**
    - Create React frontend with Material 3 design
    - Implement document upload interface
    - Create search and retrieval functionality
    - Develop secure document viewing capabilities
    - Add confidence score visualization

5. **Phase 5: Testing and Optimization**
    - Performance testing with various document types
    - Optimize Lambda configurations (memory, timeout)
    - Enhance error handling and logging
    - Document the system for presentation
    - Prepare demonstration of type-specific processing capabilities

## Scalability Considerations

- **Document Processing**:
    - Chunking strategy for large documents
    - Lambda concurrency limits set appropriately
    - Efficient use of Lambda memory allocation

- **Metadata Storage**:
    - DynamoDB on-demand capacity for hackathon demo
    - Partitioning strategy optimized for common queries
    - Efficient indexing to support search patterns

## Consequences

- Enhanced document processing capabilities
- Reduced manual document handling
- Scalable system that can handle varying document loads
- Improved searchability and accessibility of document content
- Potential for advanced analytics across document collections

## Hackathon Success Metrics

1. **Functional Completeness**:
    - End-to-end document processing workflow works reliably
    - Type-specific document processing shows enhanced extraction accuracy
    - Field name normalization handles terminology variations
    - AI-based document analysis provides meaningful insights
    - Search functionality returns relevant results across document types
    - All core user stories are addressed

2. **Technical Excellence**:
    - Effective use of serverless architectural patterns
    - Proper implementation of event-driven design
    - Sophisticated document schema system with field aliases
    - Intelligent handling of document variations and field name differences
    - Confidence scoring for extraction quality assessment
    - Efficient DynamoDB data modeling
    - Clean code with appropriate error handling

3. **Presentation Quality**:
    - Clear demonstration of the system's capabilities
    - Well-documented architecture and implementation
    - Compelling explanation of technical choices
    - Demonstration of potential real-world applications

## Future Enhancements (Post-Hackathon)

- Support for additional document formats (DOCX, PPTX, etc.)
- Advanced document classification capabilities
- Handling of non-text content (images, charts, diagrams)
- Multi-language support
- Integration with existing document repositories
- Machine learning for automatic field alias discovery
- User feedback loop for continual improvement of extraction accuracy
- Advanced field validation rules (regex, cross-field validation, etc.)
- Template learning from document examples

## References

- AWS Lambda best practices
- Amazon Bedrock documentation
- Document processing industry standards
- AWS Well-Architected Framework
