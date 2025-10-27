# Docsith Quick Start Guide

## Prerequisites

1. **AWS CLI configured**

   ```bash
   aws configure
   ```

2. **API Keys** (get these first!)

   - [Google Gemini API](https://aistudio.google.com/) - Free tier available
   - [OCRSpace API](https://ocr.space/OCRAPI) - Free tier: 25,000 requests/month

3. **Node.js and CDK CLI**
   ```bash
   npm install -g aws-cdk
   ```

## Quick Deploy

```bash
# 1. Set your API keys
export GEMINI_API_KEY=your_gemini_api_key_here
export OCRSPACE_API_KEY=your_ocrspace_api_key_here

# 2. Deploy infrastructure
cd cdk
./deploy.sh

# 3. Update frontend config (use the API URL from deployment output)
cd ../frontend
echo "REACT_APP_API_ENDPOINT=https://your-api-url.execute-api.us-east-1.amazonaws.com/prod" > .env
echo "REACT_APP_S3_BUCKET=your-bucket-name" >> .env
echo "REACT_APP_AWS_REGION=us-east-1" >> .env

# 4. Start frontend
npm install
npm start
```

## Test Your Deployment

```bash
cd cdk
./verify.sh
```

## 📁 File Support

- **Images**: PNG, JPG, JPEG, GIF, BMP, TIFF
- **Documents**: PDF, TXT, Markdown
- **Size Limit**: 50MB per file

## 🆘 Need Help?

- Check `cdk/README.md` for detailed documentation
- Look at CloudWatch logs: `/aws/lambda/docsith-processor`
- Run `./verify.sh` to diagnose issues

## 🗑️ Cleanup

```bash
cd cdk
./destroy.sh
```
