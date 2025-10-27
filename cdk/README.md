# Docsith CDK Infrastructure

This CDK stack deploys the complete infrastructure for the Docsith document processing application.

## Infrastructure Components

### AWS Services Deployed

1. **Lambda Function** (`docsith-processor`)

   - Handles API requests and S3 event processing
   - Runtime: Java 21 with Quarkus
   - Memory: 1024 MB
   - Timeout: 5 minutes

2. **API Gateway** (`DocsithApi`)

   - REST API for frontend communication
   - CORS enabled for cross-origin requests
   - Endpoints:
     - `POST /v1/get-presigned-url` - Get S3 upload URL
     - `GET /v1/document-status/{s3Key}` - Check processing status

3. **S3 Bucket** (`docsith-documents-{account}`)

   - Document storage with versioning disabled
   - CORS configured for web uploads
   - Event notifications trigger Lambda on file upload

4. **DynamoDB Table** (`DocumentMetadata`)
   - Stores document metadata and processing results
   - Partition key: `documentId`
   - Global Secondary Index: `S3KeyIndex` for S3 key lookups
   - Pay-per-request billing

### Environment Variables

The Lambda function requires these environment variables:

- `DOCUMENTS_TABLE_NAME` - DynamoDB table name (auto-configured)
- `S3_BUCKET_NAME` - S3 bucket name (auto-configured)
- `AWS_REGION` - AWS region (auto-configured)
- `GEMINI_API_KEY` - Google Gemini API key (required)
- `OCRSPACE_API_KEY` - OCRSpace API key (required)

## Prerequisites

### 1. AWS CLI Configuration

```bash
aws configure
# Or use environment variables:
export AWS_ACCESS_KEY_ID=your_access_key
export AWS_SECRET_ACCESS_KEY=your_secret_key
export AWS_DEFAULT_REGION=us-east-1
```

### 2. API Keys

Get your API keys from:

- [Google AI Studio](https://aistudio.google.com/) for Gemini API
- [OCRSpace](https://ocr.space/OCRAPI) for OCR processing

```bash
export GEMINI_API_KEY=your_gemini_api_key
export OCRSPACE_API_KEY=your_ocrspace_api_key
```

### 3. CDK CLI Installation

```bash
npm install -g aws-cdk
```

## Deployment

### Quick Deploy

```bash
# Set your API keys
export GEMINI_API_KEY=your_gemini_key
export OCRSPACE_API_KEY=your_ocrspace_key

# Deploy everything
./deploy.sh
```

### Manual Deploy Steps

1. **Build Lambda Function**

   ```bash
   cd ../lambda
   mvn clean package -DskipTests
   cd ../cdk
   ```

2. **Set Environment Variables**

   ```bash
   export GEMINI_API_KEY=your_gemini_key
   export OCRSPACE_API_KEY=your_ocrspace_key
   export CDK_DEPLOY_REGION=us-east-1  # Optional, defaults to us-east-1
   ```

3. **Bootstrap CDK (first time only)**

   ```bash
   cdk bootstrap
   ```

4. **Deploy Stack**
   ```bash
   export FUNCTION_ASSET="../lambda/target/lambda-1.0.0.jar"
   cdk deploy --require-approval never
   ```

### Stack Outputs

After deployment, you'll see these outputs:

- **ApiUrl**: The API Gateway endpoint URL
- **BucketName**: S3 bucket name for documents
- **TableName**: DynamoDB table name
- **FunctionName**: Lambda function name

Example output:

```
docsith-stack

  Deployment completed successfully!

Stack ARN:
arn:aws:cloudformation:us-east-1:123456789012:stack/docsith-stack/...

 Total time: 45.67s

Outputs:
docsith-stack.ApiUrl = https://abc123def4.execute-api.us-east-1.amazonaws.com/prod/
docsith-stack.BucketName = docsith-documents-123456789012
docsith-stack.TableName = DocumentMetadata
docsith-stack.FunctionName = docsith-processor
```

## Frontend Configuration

Update your frontend `.env` file with the deployment outputs:

```bash
# .env file in frontend directory
REACT_APP_API_ENDPOINT=https://abc123def4.execute-api.us-east-1.amazonaws.com/prod
REACT_APP_S3_BUCKET=docsith-documents-123456789012
REACT_APP_AWS_REGION=us-east-1
```

## Testing the Deployment

### 1. Test API Endpoints

```bash
# Get the API URL from stack outputs
API_URL=$(aws cloudformation describe-stacks \
  --stack-name docsith-stack \
  --query 'Stacks[0].Outputs[?OutputKey==`ApiUrl`].OutputValue' \
  --output text)

# Test presigned URL endpoint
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

### 2. Monitor Logs

```bash
# Watch Lambda logs
aws logs tail /aws/lambda/docsith-processor --follow
```

## Monitoring and Debugging

### CloudWatch Logs

- Lambda function logs: `/aws/lambda/docsith-processor`
- API Gateway logs: Available in CloudWatch (if enabled)

### DynamoDB

```bash
# List all documents
aws dynamodb scan --table-name DocumentMetadata
```

### S3 Bucket

```bash
# List uploaded files
aws s3 ls s3://docsith-documents-{your-account}/
```

## Cleanup

### Quick Cleanup

```bash
./destroy.sh
```

### Manual Cleanup

```bash
# Empty S3 bucket first
aws s3 rm s3://docsith-documents-{your-account}/ --recursive

# Destroy stack
cdk destroy --force
```

## Troubleshooting

### Common Issues

1. **Lambda Build Fails**

   ```bash
   cd ../lambda
   mvn clean package -DskipTests
   ```

2. **CDK Bootstrap Error**

   ```bash
   cdk bootstrap aws://{account}/{region}
   ```

3. **Permission Denied**

   - Ensure AWS credentials have sufficient permissions
   - Check IAM roles and policies

4. **API Key Issues**
   - Verify API keys are valid and have sufficient quotas
   - Check environment variables are set correctly

### Getting Help

- Check CloudWatch logs for detailed error messages
- Use `cdk diff` to see what changes will be made
- Use `cdk doctor` to check CDK configuration

## Development

### Local Development

```bash
# Watch for changes and redeploy
cdk watch
```

### Stack Differences

```bash
# See what will change
cdk diff
```

### Useful Commands

```bash
# List all stacks
cdk list

# Show stack template
cdk synth

# Validate template
cdk doctor
```
