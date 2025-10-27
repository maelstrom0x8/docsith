# Docsith - Document Processing Lambda

This module contains the Docsith document processing Lambda functions. Docsith is an AI-powered document processing system that extracts, analyzes, and enriches document content from unstructured documents.

## Core Features

- **Document Processing**: Extract text and structured data from PDFs and text documents
- **Document Type System**: Schema-based document processing with field extraction
- **AI-Powered Analysis**: Leverage Amazon Bedrock for intelligent content extraction and analysis
- **Metadata Storage**: Save and query document metadata in DynamoDB
- **REST API**: Expose document operations through RESTful endpoints

## Project Structure

- **model**: Domain model classes
- **service**: Business logic services
- **service/impl**: Service implementations
- **web**: REST endpoints and Lambda function handlers
- **config**: Application configuration and lifecycle management
- **exceptions**: Custom exception classes

## Key Components

### Document Processing Pipeline

1. **Event Trigger**: S3 upload event triggers processing via S3EventHandler
2. **Text Extraction**: TextExtractor extracts text content from documents
3. **AI Analysis**: BedrockAiProcessor analyzes document content
4. **Field Extraction**: FieldExtractor extracts structured fields based on document type
5. **Metadata Storage**: MetadataPersister saves metadata to DynamoDB

### Document Types

The system supports predefined document types with field definitions:

- **Invoice**: InvoiceNumber, InvoiceDate, DueDate, TotalAmount, etc.
- **Resume/CV**: FullName, Email, Phone, Experience, Education, Skills, etc.

Document types have schema definitions that include:
- Field names and types
- Field aliases (alternative names)
- Required vs. optional fields
- Validation rules

### REST API Endpoints

- `GET /api/documents/types`: List available document types
- `GET /api/documents/{documentId}`: Get document metadata by ID
- `GET /api/documents/search?q=query`: Search documents by content
- `GET /api/documents/search?documentType=invoice`: Search documents by type

## Development

### Prerequisites

- JDK 11+
- Maven
- Docker (for local testing)
- AWS account with permissions for Lambda, S3, DynamoDB, and Bedrock

### Building

```bash
mvn clean package
```

### Running Locally

```bash
mvn quarkus:dev
```

### Testing

```bash
mvn test
```

### Deployment

Build native image executable:

```bash
mvn package -Pnative
```

## Configuration

Key configuration properties (in `application.properties`):

- `document.storage.bucket-name`: S3 bucket for document storage
- `document.metadata.table-name`: DynamoDB table for document metadata
- `quarkus.langchain4j.bedrock.claude.model-id`: Bedrock model for AI processing

Environment variables:
- `DOCUMENT_BUCKET_NAME`: Override S3 bucket name
- `DOCUMENT_TABLE_NAME`: Override DynamoDB table name
- `BEDROCK_MODEL_ID`: Override Bedrock model ID
