# Docsith: Smart Document Intelligence Platform

**"Transform any document into structured, searchable knowledge in seconds"**

Docsith is a serverless, AI-powered document processing system that automatically extracts, analyzes, and organizes documents using cutting-edge OCR and Google Gemini AI. Built on AWS Lambda for scalable, cost-effective processing.

## Overview

Docsith transforms static documents into structured, searchable data using AWS serverless architecture and AI processing. The system extracts text from images and PDFs, identifies entities, summarizes content, and structures data according to document type schemas.


## Getting Started

### Prerequisites

- Java 11+
- Maven
- Docker (for local testing)
- AWS CLI configured with appropriate credentials

### Setup

1. Clone the repository:

```bash
git clone https://github.com/yourusername/docsith.git
cd docsith
```

2. Build the project:

```bash
./build-deploy-fast.sh
```

## Development

### Lambda Functions

The document processing Lambda handles the core document processing workflow:

```bash
cd lambda
mvn quarkus:dev
```

### Infrastructure

## 🚀 Getting Started

### Prerequisites

1. **AWS Account** with CLI configured:

   ```bash
   aws configure
   ```

2. **API Keys** (free tiers available):

   - [Google Gemini API](https://aistudio.google.com/)
   - [OCRSpace API](https://ocr.space/OCRAPI) - 25,000 requests/month free

3. **Development Tools**:

   ```bash
   # Install CDK CLI
   npm install -g aws-cdk

   # Install Java 21 and Maven
   # Install Node.js 18+
   ```

### Quick Deploy (5 minutes)

```bash
# 1. Clone and navigate
git clone <repository-url>
cd docsith

# 2. Set your API keys
export GEMINI_API_KEY=your_gemini_api_key_here
export OCRSPACE_API_KEY=your_ocrspace_api_key_here

# 3. Deploy AWS infrastructure
cd cdk
./deploy.sh

# 4. Configure frontend (use API URL from deployment output)
cd ../frontend
echo "REACT_APP_API_ENDPOINT=https://your-api-url.execute-api.us-east-1.amazonaws.com/prod" > .env
echo "REACT_APP_S3_BUCKET=your-bucket-name" >> .env
echo "REACT_APP_AWS_REGION=us-east-1" >> .env

# 5. Start frontend
npm install
npm start
```

### Manual Setup

#### 1. Build Lambda Function

```bash
cd lambda
mvn clean package -DskipTests
```

#### 2. Deploy Infrastructure

```bash
cd ../cdk
export FUNCTION_ASSET="../lambda/target/lambda-1.0.0.jar"
export GEMINI_API_KEY=your_key
export OCRSPACE_API_KEY=your_key

cdk bootstrap  # First time only
cdk deploy --require-approval never
```

#### 3. Frontend Setup

```bash
cd ../frontend
npm install

# Create .env file with your API Gateway URL
echo "REACT_APP_API_ENDPOINT=https://your-api-url.amazonaws.com/prod" > .env
npm start
```

## 🛠️ Development

### Local Lambda Development

```bash
cd lambda

# Run tests
mvn test

# Start in dev mode (with hot reload)
mvn quarkus:dev

# Build for production
mvn clean package -Pnative  # For native compilation
```

### Frontend Development

```bash
cd frontend

# Start development server
npm start

# Build for production
npm run build

# Run tests
npm test
```


## Lambda Function Details

### Core Processing Logic

The main Lambda function handles three primary responsibilities:

1. **API Gateway Integration**: RESTful endpoints for frontend communication
2. **S3 Event Processing**: Automatic document processing on upload
3. **Background Processing**: Long-running document analysis tasks

## Testing Your Deployment

### Automated Verification

```bash
cd cdk
./verify.sh
```

### Manual Testing

#### Test API Endpoints

```bash
# Get your API URL
API_URL=$(aws cloudformation describe-stacks \
  --stack-name docsith-stack \
  --query 'Stacks[0].Outputs[?OutputKey==`ApiUrl`].OutputValue' \
  --output text)

# Test presigned URL generation
curl -X POST "$API_URL/v1/get-presigned-url" \
  -H "Content-Type: application/json" \
  -d '{
    "fileName": "test.pdf",
    "fileType": "application/pdf",
    "fileSize": 1024,
    "s3Key": "uploads/test/test.pdf",
    "documentType": "document"
  }'
```

#### Test Document Upload

```bash
# Upload a test document (using presigned URL from above)
curl -X PUT "PRESIGNED_URL_HERE" \
  -H "Content-Type: application/pdf" \
  --data-binary "@path/to/test.pdf"

# Check processing status
curl "$API_URL/v1/document-status/uploads%2Ftest%2Ftest.pdf"
```

## Configuration

### Environment Variables

| Variable               | Description             | Example                          |
| ---------------------- | ----------------------- | -------------------------------- |
| `DOCUMENTS_TABLE_NAME` | DynamoDB table name     | `DocumentMetadata`               |
| `S3_BUCKET_NAME`       | S3 bucket for documents | `docsith-documents-123456789012` |
| `AWS_REGION`           | AWS region              | `us-east-1`                      |
| `GEMINI_API_KEY`       | Google Gemini API key   | `AIza...`                        |
| `OCRSPACE_API_KEY`     | OCRSpace API key        | `K8...`                          |


## Cleanup

### Quick Cleanup

```bash
cd cdk
./destroy.sh
```

### Manual Cleanup

```bash
# Empty S3 bucket
aws s3 rm s3://your-bucket-name/ --recursive

# Delete CloudFormation stack
aws cloudformation delete-stack --stack-name docsith-stack
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request
