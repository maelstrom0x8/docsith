#!/bin/bash

# Docsith Deployment Verification Script
set -e

echo "🔍 Verifying Docsith Deployment..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Set default AWS region if not set
if [ -z "$AWS_DEFAULT_REGION" ]; then
    export AWS_DEFAULT_REGION="us-east-1"
fi

# Check if stack exists
echo -e "${BLUE}📋 Checking if stack exists...${NC}"
if ! aws cloudformation describe-stacks --stack-name docsith-stack >/dev/null 2>&1; then
    echo -e "${RED}❌ Stack 'docsith-stack' not found!${NC}"
    echo "Please deploy the stack first: ./deploy.sh"
    exit 1
fi

# Get stack outputs
echo -e "${BLUE}📊 Getting stack outputs...${NC}"
OUTPUTS=$(aws cloudformation describe-stacks --stack-name docsith-stack --query 'Stacks[0].Outputs')

API_URL=$(echo $OUTPUTS | jq -r '.[] | select(.OutputKey=="ApiUrl") | .OutputValue')
BUCKET_NAME=$(echo $OUTPUTS | jq -r '.[] | select(.OutputKey=="BucketName") | .OutputValue')
TABLE_NAME=$(echo $OUTPUTS | jq -r '.[] | select(.OutputKey=="TableName") | .OutputValue')
FUNCTION_NAME=$(echo $OUTPUTS | jq -r '.[] | select(.OutputKey=="FunctionName") | .OutputValue')

echo -e "${GREEN}✅ Stack outputs retrieved:${NC}"
echo "  API URL: $API_URL"
echo "  Bucket: $BUCKET_NAME"
echo "  Table: $TABLE_NAME"
echo "  Function: $FUNCTION_NAME"

# Test API Gateway
echo -e "${BLUE}🌐 Testing API Gateway...${NC}"
HTTP_STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$API_URL")
if [ "$HTTP_STATUS" -eq 200 ] || [ "$HTTP_STATUS" -eq 404 ]; then
    echo -e "${GREEN}✅ API Gateway is accessible${NC}"
else
    echo -e "${RED}❌ API Gateway returned HTTP $HTTP_STATUS${NC}"
fi

# Test S3 bucket
echo -e "${BLUE}🪣 Testing S3 bucket...${NC}"
if aws s3api head-bucket --bucket "$BUCKET_NAME" >/dev/null 2>&1; then
    echo -e "${GREEN}✅ S3 bucket is accessible${NC}"
else
    echo -e "${RED}❌ S3 bucket is not accessible${NC}"
fi

# Test DynamoDB table
echo -e "${BLUE}🗄️  Testing DynamoDB table...${NC}"
if aws dynamodb describe-table --table-name "$TABLE_NAME" >/dev/null 2>&1; then
    echo -e "${GREEN}✅ DynamoDB table exists and is accessible${NC}"
else
    echo -e "${RED}❌ DynamoDB table is not accessible${NC}"
fi

# Test Lambda function
echo -e "${BLUE}⚡ Testing Lambda function...${NC}"
if aws lambda get-function --function-name "$FUNCTION_NAME" >/dev/null 2>&1; then
    echo -e "${GREEN}✅ Lambda function exists${NC}"
    
    # Check function status
    STATE=$(aws lambda get-function --function-name "$FUNCTION_NAME" --query 'Configuration.State' --output text)
    if [ "$STATE" = "Active" ]; then
        echo -e "${GREEN}✅ Lambda function is active${NC}"
    else
        echo -e "${YELLOW}⚠️  Lambda function state: $STATE${NC}"
    fi
else
    echo -e "${RED}❌ Lambda function is not accessible${NC}"
fi

# Test presigned URL endpoint
echo -e "${BLUE}🔗 Testing presigned URL endpoint...${NC}"
PRESIGNED_RESPONSE=$(curl -s -X POST "$API_URL/v1/get-presigned-url" \
    -H "Content-Type: application/json" \
    -d '{
        "fileName": "test.pdf",
        "fileType": "application/pdf", 
        "fileSize": 1024,
        "s3Key": "uploads/test/verification-test.pdf",
        "documentType": "document"
    }' 2>/dev/null || echo "ERROR")

if echo "$PRESIGNED_RESPONSE" | grep -q "uploadUrl"; then
    echo -e "${GREEN}✅ Presigned URL endpoint is working${NC}"
else
    echo -e "${RED}❌ Presigned URL endpoint failed${NC}"
    echo "Response: $PRESIGNED_RESPONSE"
fi

# Generate frontend .env template
echo -e "${BLUE}📝 Generating frontend .env template...${NC}"
cat > ../frontend/.env.production << EOF
# Docsith Production Environment Configuration
# Generated on $(date)

REACT_APP_API_ENDPOINT=$API_URL
REACT_APP_S3_BUCKET=$BUCKET_NAME
REACT_APP_AWS_REGION=$AWS_DEFAULT_REGION
EOF

echo -e "${GREEN}✅ Frontend .env.production file created${NC}"

# Summary
echo -e "${BLUE}📋 Deployment Verification Summary:${NC}"
echo -e "${GREEN}🎉 Docsith infrastructure verification completed!${NC}"
echo ""
echo -e "${YELLOW}Next steps:${NC}"
echo "1. Copy the API URL to your frontend .env file:"
echo "   REACT_APP_API_ENDPOINT=$API_URL"
echo ""
echo "2. Build and deploy your frontend"
echo ""
echo "3. Test the complete flow:"
echo "   - Upload a document through the frontend"
echo "   - Check CloudWatch logs for processing"
echo "   - Verify results in DynamoDB"

echo -e "${GREEN}✨ Verification complete!${NC}"
