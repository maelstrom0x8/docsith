#!/bin/bash

# Docsith CDK Destroy Script
set -e

echo "🗑️  Destroying Docsith CDK Stack..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Confirm destruction
echo -e "${RED}⚠️  WARNING: This will destroy all Docsith infrastructure!${NC}"
echo -e "${YELLOW}This includes:${NC}"
echo "  - S3 bucket and all uploaded documents"
echo "  - DynamoDB table and all metadata"
echo "  - Lambda function"
echo "  - API Gateway"
echo ""
read -p "Are you sure you want to proceed? (yes/no): " -r
echo ""

if [[ ! $REPLY =~ ^[Yy][Ee][Ss]$ ]]; then
    echo -e "${BLUE}Operation cancelled.${NC}"
    exit 0
fi

# Set default AWS region if not set
if [ -z "$CDK_DEPLOY_REGION" ]; then
    export CDK_DEPLOY_REGION="us-east-1"
    echo -e "${YELLOW}⚠️  Using default region: $CDK_DEPLOY_REGION${NC}"
fi

# Get AWS account ID
if [ -z "$CDK_DEPLOY_ACCOUNT" ]; then
    export CDK_DEPLOY_ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
    echo -e "${BLUE}🔍 Detected AWS Account: $CDK_DEPLOY_ACCOUNT${NC}"
fi

# Empty S3 bucket first (required for deletion)
BUCKET_NAME="docsith-documents-$CDK_DEPLOY_ACCOUNT"
echo -e "${BLUE}🗑️  Emptying S3 bucket: $BUCKET_NAME${NC}"

if aws s3api head-bucket --bucket "$BUCKET_NAME" 2>/dev/null; then
    aws s3 rm "s3://$BUCKET_NAME" --recursive
    echo -e "${GREEN}✅ S3 bucket emptied${NC}"
else
    echo -e "${YELLOW}⚠️  S3 bucket not found or already deleted${NC}"
fi

# Destroy the CDK stack
echo -e "${BLUE}💥 Destroying CDK stack...${NC}"
cdk destroy --force

echo -e "${GREEN}✅ Docsith infrastructure destroyed successfully!${NC}"
