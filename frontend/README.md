# Docsith Frontend

This is the React frontend for the Docsith document processing system with Material 3 design.

## Features

- Material 3 Design System
- Drag & drop file upload
- Real-time upload progress
- Document type selection
- Search and view processed documents

## Configuration

### Environment Variables

Create a `.env` file in the frontend directory based on `.env.example`:

```bash
cp .env.example .env
```

Then configure the following variables:

- `REACT_APP_S3_BUCKET`: Your S3 bucket name
- `REACT_APP_AWS_REGION`: AWS region where your bucket is located
- `REACT_APP_API_ENDPOINT`: Your API Gateway endpoint URL

### API Endpoints Required

The frontend expects the following API endpoints to be available:

1. `POST /get-presigned-url` - Get presigned URL for S3 upload

   - Request body: `{ fileName, fileType, s3Key, documentType }`
   - Response: `{ uploadUrl, fields }`

2. `GET /document-status/{s3Key}` - Check document processing status
   - Response: `{ status, documentId, error }`

## Development

```bash
# Install dependencies
yarn install

# Start development server
yarn dev

# Build for production
yarn build
```

## Upload Flow

1. User selects/drops files in the upload area
2. Frontend requests presigned URL from API
3. Files are uploaded directly to S3 using presigned URLs
4. S3 upload triggers Lambda processing
5. Frontend polls for processing completion
6. Results are displayed with status updates

## File Support

- **Documents**: PDF
- **Images**: PNG, JPG, JPEG, GIF, BMP, TIFF
- **Text**: TXT, MD

All files are processed using OCR (for images/PDFs) and AI analysis for content extraction.
