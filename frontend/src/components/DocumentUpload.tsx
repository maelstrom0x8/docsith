import React, { useState, useCallback } from 'react';
import {
	Card,
	CardContent,
	Typography,
	Button,
	Box,
	FormControl,
	InputLabel,
	Select,
	MenuItem,
	LinearProgress,
	Alert,
	Chip,
	Grid,
} from '@mui/material';
import { CloudUpload, Description, Image, PictureAsPdf } from '@mui/icons-material';
import { useDropzone } from 'react-dropzone';
import type { FileRejection, FileError } from 'react-dropzone';
import axios, { AxiosError } from 'axios';

interface UploadedFile {
	file: File;
	id: string;
	status: 'uploading' | 'processing' | 'completed' | 'error';
	progress: number;
	documentType: string;
	error?: string;
	s3Key?: string;
	documentId?: string;
	uploadStartTime?: Date;
	processingStartTime?: Date;
	completedTime?: Date;
}

interface ApiError {
	message: string;
	code?: string;
	details?: string;
}

// Configuration - these should be set in environment variables
const API_ENDPOINT = import.meta.env.REACT_APP_API_ENDPOINT;

// File validation constants
const MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB
const ALLOWED_EXTENSIONS = ['pdf', 'png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff', 'txt', 'md'];
const ALLOWED_MIME_TYPES = [
	'application/pdf',
	'image/png',
	'image/jpeg',
	'image/gif',
	'image/bmp',
	'image/tiff',
	'text/plain',
	'text/markdown',
];

// API timeouts and retry configuration
const UPLOAD_TIMEOUT = 60000; // 60 seconds
const STATUS_POLL_INTERVAL = 5000; // 5 seconds
const MAX_STATUS_POLL_ATTEMPTS = 60; // 5 minutes total
const RETRY_DELAY = 2000; // 2 seconds

/**
 * Validates file before upload
 */
const validateFile = (file: File): { isValid: boolean; error?: string } => {
	// Check file size
	if (file.size > MAX_FILE_SIZE) {
		return {
			isValid: false,
			error: `File size exceeds ${MAX_FILE_SIZE / 1024 / 1024}MB limit`,
		};
	}

	// Check file extension
	const extension = file.name.toLowerCase().split('.').pop();
	if (!extension || !ALLOWED_EXTENSIONS.includes(extension)) {
		return {
			isValid: false,
			error: `File type .${extension} not supported. Allowed: ${ALLOWED_EXTENSIONS.join(', ')}`,
		};
	}

	// Check MIME type
	if (!ALLOWED_MIME_TYPES.includes(file.type)) {
		return {
			isValid: false,
			error: `MIME type ${file.type} not supported`,
		};
	}

	// Check for malicious file names
	if (file.name.includes('..') || file.name.includes('/') || file.name.includes('\\')) {
		return {
			isValid: false,
			error: 'Invalid file name',
		};
	}

	return { isValid: true };
};

/**
 * Generates a secure S3 key for the uploaded file
 */
const generateS3Key = (fileName: string, documentType: string): string => {
	const timestamp = new Date().toISOString().replace(/[:.]/g, '-');
	const randomId = Math.random().toString(36).substring(2, 15);
	const sanitizedFileName = fileName.replace(/[^a-zA-Z0-9.-]/g, '_');
	return `uploads/${documentType}/${timestamp}-${randomId}-${sanitizedFileName}`;
};

/**
 * Handles API errors with proper error extraction
 */
const handleApiError = (error: unknown): string => {
	if (axios.isAxiosError(error)) {
		const axiosError = error as AxiosError<ApiError>;
		if (axiosError.response?.data?.message) {
			return axiosError.response.data.message;
		}
		if (axiosError.response?.status === 413) {
			return 'File too large for upload';
		}
		if (axiosError.response?.status === 429) {
			return 'Too many requests. Please try again later';
		}
		if (axiosError.response?.status && axiosError.response.status >= 500) {
			return 'Server error. Please try again later';
		}
		return axiosError.message || 'Upload failed';
	}
	return error instanceof Error ? error.message : 'Unknown error occurred';
};

const DocumentUpload: React.FC = () => {
	const [uploadedFiles, setUploadedFiles] = useState<UploadedFile[]>([]);
	const [defaultDocumentType, setDefaultDocumentType] = useState('document');
	const [isApiConfigured, setIsApiConfigured] = useState(true);

	// Check if API is configured
	React.useEffect(() => {
		const configured = API_ENDPOINT !== 'https://your-api-gateway-url.amazonaws.com/prod';
		setIsApiConfigured(configured);
	}, []);

	const documentTypes = [
		{ value: 'document', label: 'General Document' },
		{ value: 'invoice', label: 'Invoice' },
		{ value: 'contract', label: 'Contract' },
		{ value: 'receipt', label: 'Receipt' },
		{ value: 'id_document', label: 'ID Document' },
	];

	const onDrop = useCallback(
		(acceptedFiles: File[], rejectedFiles: FileRejection[]) => {
			// Handle rejected files
			if (rejectedFiles.length > 0) {
				rejectedFiles.forEach((rejection) => {
					const errorMessages = rejection.errors.map((error: FileError) => {
						switch (error.code) {
							case 'file-too-large':
								return `File "${rejection.file.name}" is too large (max ${MAX_FILE_SIZE / 1024 / 1024}MB)`;
							case 'file-invalid-type':
								return `File "${rejection.file.name}" has invalid type`;
							default:
								return `File "${rejection.file.name}": ${error.message}`;
						}
					});

					console.warn('File rejected:', rejection.file.name, errorMessages);

					// Add rejected file to the list with error status
					const rejectedFile: UploadedFile = {
						file: rejection.file,
						id: Math.random().toString(36).substr(2, 9),
						status: 'error',
						progress: 0,
						documentType: defaultDocumentType,
						error: errorMessages.join(', '),
					};

					setUploadedFiles((prev) => [...prev, rejectedFile]);
				});
			}

			// Process accepted files
			const validFiles: UploadedFile[] = [];

			acceptedFiles.forEach((file) => {
				const validation = validateFile(file);

				if (validation.isValid) {
					validFiles.push({
						file,
						id: Math.random().toString(36).substr(2, 9),
						status: 'uploading',
						progress: 0,
						documentType: defaultDocumentType,
					});
				} else {
					// Add invalid file with error status
					const invalidFile: UploadedFile = {
						file,
						id: Math.random().toString(36).substr(2, 9),
						status: 'error',
						progress: 0,
						documentType: defaultDocumentType,
						error: validation.error,
					};

					setUploadedFiles((prev) => [...prev, invalidFile]);
				}
			});

			// Add valid files to state
			if (validFiles.length > 0) {
				setUploadedFiles((prev) => [...prev, ...validFiles]);

				// Start upload process for valid files
				validFiles.forEach((uploadedFile) => {
					uploadToS3(uploadedFile);
				});
			}
		},
		[defaultDocumentType]
	);

	const uploadToS3 = async (uploadedFile: UploadedFile) => {
		try {
			// Validate file before upload
			const validation = validateFile(uploadedFile.file);
			if (!validation.isValid) {
				setUploadedFiles((prev) =>
					prev.map((file) =>
						file.id === uploadedFile.id ? { ...file, status: 'error', error: validation.error || 'Invalid file' } : file
					)
				);
				return;
			}

			// Validate environment configuration
			if (!API_ENDPOINT) {
				setUploadedFiles((prev) =>
					prev.map((file) =>
						file.id === uploadedFile.id ? { ...file, status: 'error', error: 'API endpoint not configured' } : file
					)
				);
				return;
			}

			// Generate secure S3 key
			const s3Key = generateS3Key(uploadedFile.file.name, uploadedFile.documentType);

			// Get presigned URL from API
			const presignedUrlResponse = await axios.post(
				`${API_ENDPOINT}/get-presigned-url`,
				{
					fileName: uploadedFile.file.name,
					fileType: uploadedFile.file.type,
					fileSize: uploadedFile.file.size,
					s3Key: s3Key,
					documentType: uploadedFile.documentType,
				},
				{
					timeout: UPLOAD_TIMEOUT,
					headers: {
						'Content-Type': 'application/json',
					},
				}
			);

			const { uploadUrl, fields } = presignedUrlResponse.data;

			if (!uploadUrl) {
				throw new Error('Failed to get upload URL from server');
			}

			// Create FormData for S3 upload
			const formData = new FormData();

			// Add all the fields from the presigned POST
			if (fields) {
				Object.entries(fields).forEach(([key, value]) => {
					formData.append(key, value as string);
				});
			}

			// Add the file last (required for presigned POST)
			formData.append('file', uploadedFile.file);

			// Upload to S3 with progress tracking
			await axios.post(uploadUrl, formData, {
				timeout: UPLOAD_TIMEOUT,
				headers: {
					'Content-Type': 'multipart/form-data',
				},
				onUploadProgress: (progressEvent) => {
					if (progressEvent.total) {
						const progress = Math.round((progressEvent.loaded / progressEvent.total) * 100);
						setUploadedFiles((prev) =>
							prev.map((file) => (file.id === uploadedFile.id ? { ...file, progress: progress, s3Key: s3Key } : file))
						);
					}
				},
			});

			// Mark as completed upload and start processing
			setUploadedFiles((prev) =>
				prev.map((file) => (file.id === uploadedFile.id ? { ...file, status: 'processing', progress: 100, s3Key: s3Key } : file))
			);

			// Start polling for processing completion
			await pollProcessingStatus(uploadedFile.id, s3Key);
		} catch (error) {
			console.error('Upload failed:', error);
			const errorMessage = handleApiError(error);

			setUploadedFiles((prev) =>
				prev.map((file) =>
					file.id === uploadedFile.id ? { ...file, status: 'error', error: `Upload failed: ${errorMessage}` } : file
				)
			);
		}
	};

	const pollProcessingStatus = async (fileId: string, s3Key: string) => {
		let attempts = 0;

		const poll = async (): Promise<void> => {
			try {
				attempts++;

				const response = await axios.get(`${API_ENDPOINT}/document-status/${encodeURIComponent(s3Key)}`, {
					timeout: 10000, // 10 second timeout for status checks
					headers: {
						Accept: 'application/json',
					},
				});

				const { status, documentId, error, progress } = response.data;

				// Update progress if available
				if (progress !== undefined) {
					setUploadedFiles((prev) =>
						prev.map((file) => (file.id === fileId ? { ...file, progress: Math.max(file.progress || 0, progress) } : file))
					);
				}

				switch (status) {
					case 'COMPLETED':
						setUploadedFiles((prev) =>
							prev.map((file) =>
								file.id === fileId ? { ...file, status: 'completed', documentId: documentId, progress: 100 } : file
							)
						);
						return; // Stop polling

					case 'FAILED':
						setUploadedFiles((prev) =>
							prev.map((file) => (file.id === fileId ? { ...file, status: 'error', error: error || 'Processing failed' } : file))
						);
						return; // Stop polling

					case 'PROCESSING':
					case 'PENDING':
						// Continue processing - check if we should keep polling
						if (attempts < MAX_STATUS_POLL_ATTEMPTS) {
							setTimeout(poll, STATUS_POLL_INTERVAL);
						} else {
							// Timeout after maximum attempts
							setUploadedFiles((prev) =>
								prev.map((file) =>
									file.id === fileId ? { ...file, status: 'error', error: 'Processing timeout - please try again' } : file
								)
							);
						}
						break;

					default:
						console.warn(`Unknown status: ${status}`);
						if (attempts < MAX_STATUS_POLL_ATTEMPTS) {
							setTimeout(poll, STATUS_POLL_INTERVAL);
						} else {
							setUploadedFiles((prev) =>
								prev.map((file) => (file.id === fileId ? { ...file, status: 'error', error: 'Unknown processing status' } : file))
							);
						}
						break;
				}
			} catch (error) {
				console.error('Error polling status:', error);

				const errorMessage = handleApiError(error);

				// Retry on certain errors, fail immediately on others
				if (
					attempts < MAX_STATUS_POLL_ATTEMPTS &&
					axios.isAxiosError(error) &&
					(error.code === 'ECONNRESET' || error.code === 'ETIMEDOUT' || (error.response?.status && error.response.status >= 500))
				) {
					// Retry with exponential backoff for temporary errors
					const retryDelay = Math.min(RETRY_DELAY * Math.pow(2, attempts - 1), 30000);
					setTimeout(poll, retryDelay);
				} else {
					// Permanent error or too many retries
					setUploadedFiles((prev) =>
						prev.map((file) =>
							file.id === fileId ? { ...file, status: 'error', error: `Status check failed: ${errorMessage}` } : file
						)
					);
				}
			}
		};

		// Start polling after initial delay
		setTimeout(poll, STATUS_POLL_INTERVAL);
	};

	const { getRootProps, getInputProps, isDragActive } = useDropzone({
		onDrop,
		accept: {
			'application/pdf': ['.pdf'],
			'image/png': ['.png'],
			'image/jpeg': ['.jpg', '.jpeg'],
			'image/gif': ['.gif'],
			'image/bmp': ['.bmp'],
			'image/tiff': ['.tiff'],
			'text/plain': ['.txt'],
			'text/markdown': ['.md'],
		},
		multiple: true,
		maxSize: MAX_FILE_SIZE,
		validator: (file) => {
			// Additional custom validation
			const validation = validateFile(file);
			if (!validation.isValid) {
				return {
					code: 'validation-failed',
					message: validation.error || 'File validation failed',
				};
			}
			return null;
		},
	});

	const retryUpload = (fileId: string) => {
		const file = uploadedFiles.find((f) => f.id === fileId);
		if (file && file.status === 'error') {
			// Reset file state for retry
			const retryFile: UploadedFile = {
				...file,
				status: 'uploading',
				progress: 0,
				error: undefined,
				uploadStartTime: new Date(),
			};

			setUploadedFiles((prev) => prev.map((f) => (f.id === fileId ? retryFile : f)));

			uploadToS3(retryFile);
		}
	};

	const removeFile = (fileId: string) => {
		setUploadedFiles((prev) => prev.filter((f) => f.id !== fileId));
	};

	const clearAllFiles = () => {
		// Only clear completed and errored files, keep uploading/processing ones
		setUploadedFiles((prev) => prev.filter((f) => f.status === 'uploading' || f.status === 'processing'));
	};

	const clearCompletedFiles = () => {
		setUploadedFiles((prev) => prev.filter((f) => f.status !== 'completed'));
	};

	const getFileIcon = (fileName: string) => {
		const extension = fileName.toLowerCase().split('.').pop();
		if (extension === 'pdf') return <PictureAsPdf color="error" />;
		if (['png', 'jpg', 'jpeg', 'gif', 'bmp', 'tiff'].includes(extension || '')) return <Image color="info" />;
		return <Description color="action" />;
	};

	const getStatusColor = (status: UploadedFile['status']) => {
		switch (status) {
			case 'uploading':
				return 'info';
			case 'processing':
				return 'warning';
			case 'completed':
				return 'success';
			case 'error':
				return 'error';
			default:
				return 'default';
		}
	};

	const getStatusText = (status: UploadedFile['status']) => {
		switch (status) {
			case 'uploading':
				return 'Uploading...';
			case 'processing':
				return 'Processing...';
			case 'completed':
				return 'Completed';
			case 'error':
				return 'Error';
			default:
				return 'Unknown';
		}
	};

	return (
		<Box>
			<Typography variant="h4" gutterBottom sx={{ mb: 3, fontWeight: 400 }}>
				Upload Documents
			</Typography>

			{!isApiConfigured && (
				<Alert severity="warning" sx={{ mb: 3 }}>
					<Typography variant="body2">
						<strong>Configuration Required:</strong> Please set up your API endpoint in the environment variables. Create a{' '}
						<code>.env</code> file based on <code>.env.example</code> and configure <code>REACT_APP_API_ENDPOINT</code>.
					</Typography>
				</Alert>
			)}

			<Grid container spacing={3}>
				<Grid item xs={12} md={8}>
					<Card sx={{ mb: 3 }}>
						<CardContent>
							<Box
								{...getRootProps()}
								sx={{
									border: '2px dashed',
									borderColor: isDragActive ? 'primary.main' : 'grey.300',
									borderRadius: 2,
									p: 4,
									textAlign: 'center',
									cursor: 'pointer',
									bgcolor: isDragActive ? 'primary.50' : 'grey.50',
									transition: 'all 0.2s ease-in-out',
									'&:hover': {
										borderColor: 'primary.main',
										bgcolor: 'primary.50',
									},
								}}
							>
								<input {...getInputProps()} />
								<CloudUpload sx={{ fontSize: 48, color: 'primary.main', mb: 2 }} />
								<Typography variant="h6" gutterBottom>
									{isDragActive ? 'Drop files here...' : 'Drag & drop files here'}
								</Typography>
								<Typography variant="body2" color="text.secondary" gutterBottom>
									Or click to select files
								</Typography>
								<Typography variant="caption" color="text.secondary">
									Supports PDF, images (PNG, JPG, GIF, BMP, TIFF), and text files
								</Typography>
								<Box sx={{ mt: 2 }}>
									<Button variant="outlined" sx={{ borderRadius: 20 }}>
										Choose Files
									</Button>
								</Box>
							</Box>
						</CardContent>
					</Card>

					{uploadedFiles.length > 0 && (
						<Card>
							<CardContent>
								<Typography variant="h6" gutterBottom>
									Uploaded Files
								</Typography>
								<Box>
									{uploadedFiles.map((uploadedFile) => (
										<Box
											key={uploadedFile.id}
											sx={{
												display: 'flex',
												alignItems: 'center',
												p: 2,
												border: '1px solid',
												borderColor: 'grey.200',
												borderRadius: 1,
												mb: 1,
											}}
										>
											<Box sx={{ mr: 2 }}>{getFileIcon(uploadedFile.file.name)}</Box>
											<Box sx={{ flexGrow: 1, minWidth: 0 }}>
												<Typography variant="body2" noWrap>
													{uploadedFile.file.name}
												</Typography>
												<Typography variant="caption" color="text.secondary">
													{(uploadedFile.file.size / 1024 / 1024).toFixed(2)} MB • {uploadedFile.documentType}
													{uploadedFile.s3Key && ` • ${uploadedFile.s3Key}`}
													{uploadedFile.documentId && ` • ID: ${uploadedFile.documentId}`}
												</Typography>
												{uploadedFile.status === 'uploading' && (
													<LinearProgress variant="determinate" value={uploadedFile.progress} sx={{ mt: 1 }} />
												)}
												{uploadedFile.status === 'processing' && <LinearProgress sx={{ mt: 1 }} />}
												{uploadedFile.error && (
													<Alert
														severity="error"
														sx={{ mt: 1 }}
														action={
															<Button size="small" onClick={() => retryUpload(uploadedFile.id)} sx={{ color: 'error.main' }}>
																Retry
															</Button>
														}
													>
														{uploadedFile.error}
													</Alert>
												)}
											</Box>
											<Box sx={{ ml: 2 }}>
												<Chip
													label={getStatusText(uploadedFile.status)}
													color={getStatusColor(uploadedFile.status)}
													variant="outlined"
												/>
											</Box>
										</Box>
									))}
								</Box>
							</CardContent>
						</Card>
					)}
				</Grid>

				<Grid item xs={12} md={4}>
					<Card>
						<CardContent>
							<Typography variant="h6" gutterBottom>
								Settings
							</Typography>
							<FormControl fullWidth sx={{ mb: 2 }}>
								<InputLabel>Default Document Type</InputLabel>
								<Select
									value={defaultDocumentType}
									label="Default Document Type"
									onChange={(e) => setDefaultDocumentType(e.target.value)}
								>
									{documentTypes.map((type) => (
										<MenuItem key={type.value} value={type.value}>
											{type.label}
										</MenuItem>
									))}
								</Select>
							</FormControl>

							<Typography variant="body2" color="text.secondary">
								Choose a default document type for uploaded files. You can change this for individual files after upload.
							</Typography>
						</CardContent>
					</Card>

					<Card sx={{ mt: 2 }}>
						<CardContent>
							<Typography variant="h6" gutterBottom>
								Processing Features
							</Typography>
							<Box sx={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
								<Chip label="OCR Text Extraction" color="primary" variant="outlined" />
								<Chip label="AI Summarization" color="primary" variant="outlined" />
								<Chip label="Entity Extraction" color="primary" variant="outlined" />
								<Chip label="Field Detection" color="primary" variant="outlined" />
							</Box>
						</CardContent>
					</Card>
				</Grid>
			</Grid>
		</Box>
	);
};

export default DocumentUpload;
