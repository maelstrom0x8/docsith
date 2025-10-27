#!/bin/bash

# Build and deploy script for Docsith

set -e  # Exit immediately if a command exits with a non-zero status

# Print banner
echo "=================================="
echo "  Docsith - Build & Deploy Script "
echo "=================================="
echo

# Define colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Default region
DEFAULT_REGION="us-east-1"

# Parse command line arguments
while [[ $# -gt 0 ]]; do
  key="$1"
  case $key in
    -r|--region)
      REGION="$2"
      shift # past argument
      shift # past value
      ;;
    -p|--profile)
      PROFILE="$2"
      shift # past argument
      shift # past value
      ;;
    --skip-lambda)
      SKIP_LAMBDA=true
      shift # past argument
      ;;
    --skip-cdk)
      SKIP_CDK=true
      shift # past argument
      ;;
    -h|--help)
      echo "Usage: $0 [options]"
      echo "Options:"
      echo "  -r, --region REGION   AWS region to deploy to (default: $DEFAULT_REGION)"
      echo "  -p, --profile PROFILE AWS profile to use"
      echo "  --skip-lambda         Skip Lambda build"
      echo "  --skip-cdk            Skip CDK build and deploy"
      echo "  -h, --help            Show this help message"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

# Set default region if not specified
REGION=${REGION:-$DEFAULT_REGION}
echo -e "${YELLOW}Using AWS region: $REGION${NC}"

# Set AWS profile if specified
if [ -n "$PROFILE" ]; then
  PROFILE_ARG="--profile $PROFILE"
  export AWS_PROFILE="$PROFILE"
  echo -e "${YELLOW}Using AWS profile: $PROFILE${NC}"
else
  PROFILE_ARG=""
fi

# Build Lambda function
if [ -z "$SKIP_LAMBDA" ]; then
  echo
  echo -e "${GREEN}Building Lambda function...${NC}"
  cd lambda
  mvn clean package
  cd ..
  echo -e "${GREEN}Lambda build complete.${NC}"
else
  echo -e "${YELLOW}Skipping Lambda build.${NC}"
fi

# Build and deploy CDK infrastructure
if [ -z "$SKIP_CDK" ]; then
  echo
  echo -e "${GREEN}Building and deploying CDK infrastructure...${NC}"
  cd cdk
  mvn clean package
  
  # Deploy CDK stack
  echo
  echo -e "${GREEN}Deploying CDK stack...${NC}"
  npx cdk deploy --require-approval never $PROFILE_ARG --region $REGION
  cd ..
  echo -e "${GREEN}CDK deployment complete.${NC}"
else
  echo -e "${YELLOW}Skipping CDK build and deploy.${NC}"
fi

echo
echo -e "${GREEN}Deployment complete!${NC}"
echo
echo "=================================="
echo "  Docsith deployment successful   "
echo "=================================="
