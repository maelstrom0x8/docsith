#!/bin/bash

# Docsith CDK Deployment Script
set -e

echo "Starting Docsith CDK Deployment..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Check if required environment variables are set
echo -e "${BLUE}Checking environment variables...${NC}"

if [ -z "$GEMINI_API_KEY" ]; then
    echo -e "${RED}Error: GEMINI_API_KEY environment variable is not set${NC}"
    echo "Please set your Google Gemini API key:"
    echo "export GEMINI_API_KEY=your_api_key_here"
    exit 1
fi

if [ -z "$OCRSPACE_API_KEY" ]; then
    echo -e "${RED}Error: OCRSPACE_API_KEY environment variable is not set${NC}"
    echo "Please set your OCRSpace API key:"
    echo "export OCRSPACE_API_KEY=your_api_key_here"
    exit 1
fi

# Set default AWS region if not set
if [ -z "$CDK_DEPLOY_REGION" ]; then
    export CDK_DEPLOY_REGION="us-east-1"
    echo -e "${YELLOW} Using default region: $CDK_DEPLOY_REGION${NC}"
fi

# Get AWS account ID
if [ -z "$CDK_DEPLOY_ACCOUNT" ]; then
    export CDK_DEPLOY_ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
    echo -e "${BLUE}Detected AWS Account: $CDK_DEPLOY_ACCOUNT${NC}"
fi

echo -e "${GREEN}Environment variables configured${NC}"

# Build the Lambda function
echo -e "${BLUE}Building Lambda function...${NC}"
cd ../lambda
mvn clean package -DskipTests
cd ../cdk

# Set the function asset path
export FUNCTION_ASSET="../lambda/target/docsith-runner.jar"

if [ ! -f "$FUNCTION_ASSET" ]; then
    echo -e "${RED}Error: Lambda JAR not found at $FUNCTION_ASSET${NC}"
    echo "Please build the Lambda function first:"
    echo "cd ../lambda && mvn clean package"
    exit 1
fi

echo -e "${GREEN}Lambda function built successfully${NC}"

# Install CDK if not already installed
if ! command -v cdk &> /dev/null; then
    echo -e "${YELLOW}CDK CLI not found. Installing...${NC}"
    npm install -g aws-cdk
fi

# Bootstrap CDK if needed
echo -e "${BLUE}Bootstrapping CDK (if needed)...${NC}"
cdk bootstrap aws://$CDK_DEPLOY_ACCOUNT/$CDK_DEPLOY_REGION

# Deploy the stack
echo -e "${BLUE}Deploying CDK stack...${NC}"

# Replace placeholders in the Lambda environment
CDK_CONTEXT=$(cat <<EOF
{
  "geminiApiKey": "$GEMINI_API_KEY",
  "ocrSpaceApiKey": "$OCRSPACE_API_KEY"
}
EOF
)

# Deploy with context
cdk deploy --require-approval never \
  --context geminiApiKey="$GEMINI_API_KEY" \
  --context ocrSpaceApiKey="$OCRSPACE_API_KEY"

echo -e "${GREEN}Deployment completed successfully!${NC}"

# Get stack outputs
echo -e "${BLUE}Stack Outputs:${NC}"
aws cloudformation describe-stacks \
  --stack-name docsith-stack \
  --region $CDK_DEPLOY_REGION \
  --query 'Stacks[0].Outputs[*].[OutputKey,OutputValue]' \
  --output table

echo -e "${GREEN}Docsith infrastructure deployed successfully!${NC}"
echo -e "${YELLOW}Don't forget to update your frontend .env file with the API Gateway URL${NC}"
