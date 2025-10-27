import React, { useState } from 'react';
import {
	Card,
	CardContent,
	Typography,
	TextField,
	Button,
	Box,
	FormControl,
	InputLabel,
	Select,
	MenuItem,
	Chip,
	Grid,
	List,
	ListItem,
	ListItemText,
	ListItemSecondaryAction,
	IconButton,
	Accordion,
	AccordionSummary,
	AccordionDetails,
	LinearProgress,
	Divider,
} from '@mui/material';
import { Search, FilterList, Visibility, Download, ExpandMore, Description, PictureAsPdf, Image } from '@mui/icons-material';

interface SearchResult {
	id: string;
	fileName: string;
	documentType: string;
	summary: string;
	uploadDate: string;
	confidence: number;
	extractedFields: Record<string, any>;
	entities: Array<{ type: string; value: string; confidence: number }>;
	fileSize: number;
	contentType: string;
}

const DocumentSearch: React.FC = () => {
	const [searchQuery, setSearchQuery] = useState('');
	const [documentTypeFilter, setDocumentTypeFilter] = useState('all');
	const [searchResults, setSearchResults] = useState<SearchResult[]>([]);
	const [isSearching, setIsSearching] = useState(false);
	const [hasSearched, setHasSearched] = useState(false);

	const documentTypes = [
		{ value: 'all', label: 'All Documents' },
		{ value: 'document', label: 'General Document' },
		{ value: 'invoice', label: 'Invoice' },
		{ value: 'contract', label: 'Contract' },
		{ value: 'receipt', label: 'Receipt' },
		{ value: 'id_document', label: 'ID Document' },
	];

	// Mock data for demonstration
	const mockResults: SearchResult[] = [
		{
			id: '1',
			fileName: 'invoice_2024_001.pdf',
			documentType: 'invoice',
			summary:
				'Invoice from ABC Company for consulting services. Total amount $2,500.00 due by January 31, 2024. Services include software development and technical consultation.',
			uploadDate: '2024-01-15',
			confidence: 0.92,
			extractedFields: {
				INVOICE_NUMBER: 'INV-2024-001',
				VENDOR_NAME: 'ABC Company',
				TOTAL_AMOUNT: '$2,500.00',
				DUE_DATE: '2024-01-31',
				CUSTOMER_NAME: 'XYZ Corp',
			},
			entities: [
				{ type: 'ORGANIZATION', value: 'ABC Company', confidence: 0.95 },
				{ type: 'ORGANIZATION', value: 'XYZ Corp', confidence: 0.93 },
				{ type: 'MONEY', value: '$2,500.00', confidence: 0.98 },
				{ type: 'DATE', value: '2024-01-31', confidence: 0.97 },
			],
			fileSize: 1.2,
			contentType: 'application/pdf',
		},
		{
			id: '2',
			fileName: 'contract_service_agreement.pdf',
			documentType: 'contract',
			summary:
				'Service agreement between TechCorp and Digital Solutions for web development project. Contract value $15,000 with completion deadline of March 15, 2024.',
			uploadDate: '2024-01-10',
			confidence: 0.88,
			extractedFields: {
				CONTRACT_NUMBER: 'CONT-2024-005',
				PARTIES: 'TechCorp, Digital Solutions',
				VALUE: '$15,000',
				EFFECTIVE_DATE: '2024-01-01',
				EXPIRATION_DATE: '2024-03-15',
			},
			entities: [
				{ type: 'ORGANIZATION', value: 'TechCorp', confidence: 0.94 },
				{ type: 'ORGANIZATION', value: 'Digital Solutions', confidence: 0.91 },
				{ type: 'MONEY', value: '$15,000', confidence: 0.96 },
				{ type: 'DATE', value: '2024-03-15', confidence: 0.95 },
			],
			fileSize: 2.1,
			contentType: 'application/pdf',
		},
		{
			id: '3',
			fileName: 'receipt_office_supplies.jpg',
			documentType: 'receipt',
			summary:
				'Receipt from Office Depot for office supplies including paper, pens, and folders. Total amount $127.45 paid by credit card.',
			uploadDate: '2024-01-12',
			confidence: 0.85,
			extractedFields: {
				MERCHANT_NAME: 'Office Depot',
				DATE: '2024-01-12',
				TOTAL_AMOUNT: '$127.45',
				PAYMENT_METHOD: 'Credit Card',
			},
			entities: [
				{ type: 'ORGANIZATION', value: 'Office Depot', confidence: 0.92 },
				{ type: 'MONEY', value: '$127.45', confidence: 0.94 },
				{ type: 'DATE', value: '2024-01-12', confidence: 0.89 },
			],
			fileSize: 0.8,
			contentType: 'image/jpeg',
		},
	];

	const handleSearch = () => {
		setIsSearching(true);
		setHasSearched(true);

		// Simulate search delay
		setTimeout(() => {
			// Filter results based on search query and document type
			let filteredResults = mockResults;

			if (searchQuery.trim()) {
				filteredResults = filteredResults.filter(
					(result) =>
						result.fileName.toLowerCase().includes(searchQuery.toLowerCase()) ||
						result.summary.toLowerCase().includes(searchQuery.toLowerCase()) ||
						Object.values(result.extractedFields).some((value) =>
							value.toString().toLowerCase().includes(searchQuery.toLowerCase())
						)
				);
			}

			if (documentTypeFilter !== 'all') {
				filteredResults = filteredResults.filter((result) => result.documentType === documentTypeFilter);
			}

			setSearchResults(filteredResults);
			setIsSearching(false);
		}, 1000);
	};

	const handleKeyPress = (event: React.KeyboardEvent) => {
		if (event.key === 'Enter') {
			handleSearch();
		}
	};

	const getFileIcon = (contentType: string) => {
		if (contentType === 'application/pdf') return <PictureAsPdf color="error" />;
		if (contentType.startsWith('image/')) return <Image color="info" />;
		return <Description color="action" />;
	};

	const getConfidenceColor = (confidence: number) => {
		if (confidence >= 0.9) return 'success';
		if (confidence >= 0.7) return 'warning';
		return 'error';
	};

	return (
		<Box>
			<Typography variant="h4" gutterBottom sx={{ mb: 3, fontWeight: 400 }}>
				Search Documents
			</Typography>

			<Card sx={{ mb: 3 }}>
				<CardContent>
					<Grid container spacing={2} alignItems="center">
						<Grid item xs={12} md={6}>
							<TextField
								fullWidth
								label="Search documents..."
								value={searchQuery}
								onChange={(e) => setSearchQuery(e.target.value)}
								onKeyPress={handleKeyPress}
								placeholder="Enter keywords, document names, or field values"
								InputProps={{
									endAdornment: <Search color="action" />,
								}}
							/>
						</Grid>
						<Grid item xs={12} md={3}>
							<FormControl fullWidth>
								<InputLabel>Document Type</InputLabel>
								<Select
									value={documentTypeFilter}
									label="Document Type"
									onChange={(e) => setDocumentTypeFilter(e.target.value)}
									startAdornment={<FilterList sx={{ mr: 1, color: 'action.active' }} />}
								>
									{documentTypes.map((type) => (
										<MenuItem key={type.value} value={type.value}>
											{type.label}
										</MenuItem>
									))}
								</Select>
							</FormControl>
						</Grid>
						<Grid item xs={12} md={3}>
							<Button
								fullWidth
								variant="contained"
								onClick={handleSearch}
								disabled={isSearching}
								sx={{ height: 56, borderRadius: 20 }}
							>
								{isSearching ? 'Searching...' : 'Search'}
							</Button>
						</Grid>
					</Grid>
				</CardContent>
			</Card>

			{isSearching && (
				<Card sx={{ mb: 3 }}>
					<CardContent>
						<Typography variant="body2" gutterBottom>
							Searching documents...
						</Typography>
						<LinearProgress />
					</CardContent>
				</Card>
			)}

			{hasSearched && !isSearching && (
				<Card>
					<CardContent>
						<Typography variant="h6" gutterBottom>
							Search Results ({searchResults.length} {searchResults.length === 1 ? 'document' : 'documents'})
						</Typography>

						{searchResults.length === 0 ? (
							<Typography variant="body2" color="text.secondary" sx={{ textAlign: 'center', py: 4 }}>
								No documents found matching your search criteria.
							</Typography>
						) : (
							<List>
								{searchResults.map((result, index) => (
									<Box key={result.id}>
										<ListItem alignItems="flex-start" sx={{ px: 0 }}>
											<Box sx={{ display: 'flex', width: '100%' }}>
												<Box sx={{ mr: 2, mt: 1 }}>{getFileIcon(result.contentType)}</Box>
												<Box sx={{ flexGrow: 1, minWidth: 0 }}>
													<Box
														sx={{
															display: 'flex',
															alignItems: 'center',
															mb: 1,
														}}
													>
														<Typography variant="h6" sx={{ flexGrow: 1 }}>
															{result.fileName}
														</Typography>
														<Chip label={result.documentType} size="small" variant="outlined" sx={{ ml: 1 }} />
														<Chip
															label={`${Math.round(result.confidence * 100)}% confidence`}
															size="small"
															color={getConfidenceColor(result.confidence)}
															variant="outlined"
															sx={{ ml: 1 }}
														/>
													</Box>

													<Typography variant="body2" color="text.secondary" gutterBottom>
														{result.fileSize} MB • Uploaded {result.uploadDate}
													</Typography>

													<Typography variant="body2" sx={{ mb: 2 }}>
														{result.summary}
													</Typography>

													<Accordion>
														<AccordionSummary expandIcon={<ExpandMore />}>
															<Typography variant="subtitle2">Extracted Fields & Entities</Typography>
														</AccordionSummary>
														<AccordionDetails>
															<Grid container spacing={2}>
																<Grid item xs={12} md={6}>
																	<Typography variant="subtitle2" gutterBottom>
																		Extracted Fields
																	</Typography>
																	{Object.entries(result.extractedFields).map(([field, value]) => (
																		<Box key={field} sx={{ mb: 1 }}>
																			<Typography variant="caption" color="text.secondary">
																				{field}
																			</Typography>
																			<Typography variant="body2">{value}</Typography>
																		</Box>
																	))}
																</Grid>
																<Grid item xs={12} md={6}>
																	<Typography variant="subtitle2" gutterBottom>
																		Entities
																	</Typography>
																	<Box
																		sx={{
																			display: 'flex',
																			flexWrap: 'wrap',
																			gap: 1,
																		}}
																	>
																		{result.entities.map((entity, entityIndex) => (
																			<Chip
																				key={entityIndex}
																				label={`${entity.value} (${entity.type})`}
																				size="small"
																				variant="outlined"
																				color={getConfidenceColor(entity.confidence)}
																			/>
																		))}
																	</Box>
																</Grid>
															</Grid>
														</AccordionDetails>
													</Accordion>
												</Box>
												<Box
													sx={{
														ml: 2,
														display: 'flex',
														flexDirection: 'column',
														gap: 1,
													}}
												>
													<IconButton size="small" aria-label="view document">
														<Visibility />
													</IconButton>
													<IconButton size="small" aria-label="download document">
														<Download />
													</IconButton>
												</Box>
											</Box>
										</ListItem>
										{index < searchResults.length - 1 && <Divider />}
									</Box>
								))}
							</List>
						)}
					</CardContent>
				</Card>
			)}
		</Box>
	);
};

export default DocumentSearch;
